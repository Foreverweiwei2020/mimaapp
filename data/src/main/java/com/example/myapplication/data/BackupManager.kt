package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val BACKUP_PREFS_NAME = "backup_prefs"

object BackupManager {
    lateinit var prefs: SharedPreferences
    private set
    private lateinit var appContext: Context

    const val DEFAULT_INTERVAL_HOURS = 24
    const val MAX_LOCAL_BACKUPS = 5
    const val BACKUP_FORMAT_VERSION = 2
    const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    const val KEY_BACKUP_INTERVAL_HOURS = "backup_interval_hours"
    const val KEY_LAST_BACKUP_TIME = "last_backup_time"
    const val KEY_BACKUP_COUNT = "backup_count"

    private const val BACKUP_FILE_EXTENSION = ".bak"
    private val ENCRYPTED_MAGIC = byteArrayOf(0x42, 0x41, 0x4B, 0x01) // "BAK\u0001"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "backup_encryption_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12

    private val backupMutex = Mutex()

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences(BACKUP_PREFS_NAME, Context.MODE_PRIVATE)
    }

    var isAutoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, value).apply()
        }

    var backupIntervalHours: Int
        get() = prefs.getInt(KEY_BACKUP_INTERVAL_HOURS, DEFAULT_INTERVAL_HOURS)
        set(value) {
            prefs.edit().putInt(KEY_BACKUP_INTERVAL_HOURS, value.coerceIn(1, 168)).apply()
        }

    val lastBackupTime: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TIME, 0L)

    val backupCount: Int
        get() = prefs.getInt(KEY_BACKUP_COUNT, 0)

    fun getLastBackupTimeFormatted(): String {
        val time = lastBackupTime
        if (time == 0L) return ""
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(time))
    }

    fun getBackupDirectory(): File {
        val dir = File(appContext.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getBackupFiles(): List<File> {
        return getBackupDirectory().listFiles()
            ?.filter { it.extension == "bak" }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    suspend fun performBackupInternal(): Result<String> = withContext(Dispatchers.IO) {
        val accounts = AccountManager.accountsFlow.value

        val jsonArray = JSONArray()
        accounts.forEach { account ->
            val obj = JSONObject().apply {
                put("name", account.name)
                put("subtitle", account.subtitle)
                put("password", account.password)
                put("notes", account.notes)
                put("colorValue", account.color.value.toInt())
                put("initial", account.initial)
                put("category", account.category)
                put("favorite", account.favorite)
            }
            jsonArray.put(obj)
        }

        val jsonObject = JSONObject().apply {
            put("version", BACKUP_FORMAT_VERSION)
            put("timestamp", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date()))
            put("accounts", jsonArray)
        }

        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val fileName = "backup_${sdf.format(Date())}$BACKUP_FILE_EXTENSION"

        backupMutex.withLock {
            try {
                val file = File(getBackupDirectory(), fileName)
                val encryptedData = encryptBackup(jsonObject.toString(2))
                file.writeBytes(encryptedData)

                prefs.edit()
                    .putLong(KEY_LAST_BACKUP_TIME, System.currentTimeMillis())
                    .putInt(KEY_BACKUP_COUNT, backupCount + 1)
                    .apply()

                cleanupOldBackups()

                if (FtpManager.isFtpEnabled && FtpManager.isConfigured()) {
                    AppLogger.i("BackupManager: uploading encrypted backup to FTP...")
                    val uploadResult = FtpManager.uploadFile(file)
                    if (uploadResult.isSuccess) {
                        AppLogger.i("BackupManager: FTP upload successful to ${uploadResult.getOrNull()}")
                    } else {
                        AppLogger.e("BackupManager: FTP upload failed: ${uploadResult.exceptionOrNull()?.message}")
                    }
                }

                AppLogger.i("BackupManager: encrypted backup completed, saved to ${file.absolutePath}")
                Result.success(file.absolutePath)
            } catch (e: Exception) {
                AppLogger.e("BackupManager: backup failed", e)
                Result.failure(BackupException("备份失败：${e.message}", e))
            }
        }
    }

    suspend fun restoreFromBackupInternal(backupFile: File): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val encryptedData = backupFile.readBytes()
            val jsonString = decryptBackup(encryptedData)
            val jsonObject = JSONObject(jsonString)

            val accountsArray = if (jsonObject.has("accounts") && !jsonObject.isNull("accounts")) {
                jsonObject.getJSONArray("accounts")
            } else {
                JSONArray(jsonString)
            }

            var count = 0

            val parsedAccounts = mutableListOf<AccountEntity>()

            for (i in 0 until accountsArray.length()) {
                val obj = accountsArray.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                if (name.isNotBlank()) {
                    val updatedAt = try {
                        if (obj.has("updatedAt")) obj.getLong("updatedAt") else System.currentTimeMillis()
                    } catch (e: Exception) {
                        System.currentTimeMillis()
                    }
                    parsedAccounts.add(
                        AccountEntity(
                            name = name,
                            subtitle = obj.optString("subtitle", "").trim(),
                            password = obj.optString("password", "").trim(),
                            notes = obj.optString("notes", "").trim(),
                            colorValue = try { obj.getInt("colorValue") } catch (e: Exception) { 0 },
                            initial = name.firstOrNull()?.toString() ?: "?",
                            category = obj.optString("category", "默认").trim().ifEmpty { "默认" },
                            favorite = obj.optBoolean("favorite", false),
                            updatedAt = updatedAt
                        )
                    )
                    count++
                }
            }

            if (parsedAccounts.isNotEmpty()) {
                AccountManager.replaceAllAccounts(parsedAccounts)
            }

            AppLogger.i("BackupManager: restored $count accounts from encrypted backup ${backupFile.name}")
            Result.success(count)
        } catch (e: Exception) {
            AppLogger.e("BackupManager: restore failed from ${backupFile.name}", e)
            Result.failure(BackupException("${e.message}", e))
        }
    }

    fun deleteBackupFile(file: File): Result<Unit> {
        return try {
            val deleted = file.delete()
            if (deleted) {
                AppLogger.i("BackupManager: deleted backup file: ${file.name}")
                Result.success(Unit)
            } else {
                AppLogger.e("BackupManager: failed to delete backup file: ${file.name}")
                Result.failure(BackupException("无法删除备份文件：${file.name}"))
            }
        } catch (e: Exception) {
            AppLogger.e("BackupManager: exception deleting backup file: ${file.name}", e)
            Result.failure(BackupException("删除备份文件时出错：${e.message}", e))
        }
    }

    private fun cleanupOldBackups() {
        val files = getBackupFiles()
        if (files.size > MAX_LOCAL_BACKUPS) {
            files.drop(MAX_LOCAL_BACKUPS).forEach { file ->
                if (file.delete()) {
                    AppLogger.i("BackupManager: cleaned up old backup: ${file.name}")
                } else {
                    AppLogger.e("BackupManager: failed to clean up old backup: ${file.name}")
                }
            }
        }
    }

    private fun encryptBackup(jsonString: String): ByteArray {
        val plainBytes = jsonString.toByteArray(Charsets.UTF_8)
        val secretKey = getOrCreateSecretKey()

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(plainBytes)

        val outputStream = java.io.ByteArrayOutputStream()
        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry("data"))
            zip.write(ENCRYPTED_MAGIC)
            zip.write(Base64.encodeToString(iv, Base64.NO_WRAP).toByteArray(Charsets.UTF_8))
            zip.write("\n".toByteArray())
            zip.write(Base64.encodeToString(encryptedBytes, Base64.NO_WRAP).toByteArray(Charsets.UTF_8))
            zip.write("\n".toByteArray())
            zip.closeEntry()
        }
        return outputStream.toByteArray()
    }

    private fun decryptBackup(encryptedData: ByteArray): String {
        if (encryptedData.isEmpty()) {
            throw BackupException("Empty backup file")
        }

        val firstByte = encryptedData[0].toInt() and 0xFF
        val secondByte = encryptedData[1].toInt() and 0xFF
        AppLogger.d("BackupManager: decryptBackup called, data size=${encryptedData.size}, first bytes=$firstByte,$secondByte")

        val isZipFormat = encryptedData.size >= 2 &&
            encryptedData[0] == 0x50.toByte() && encryptedData[1] == 0x4B.toByte()

        if (isZipFormat) {
            return tryParseZippedBackup(encryptedData)
        }

        return tryParseUnencryptedBackup(encryptedData)
    }

    private fun tryParseZippedBackup(data: ByteArray): String {
        AppLogger.d("BackupManager: tryParseZippedBackup called")

        // 尝试作为加密备份（新版格式）解析
        try {
            return tryDecryptEncryptedBackup(data)
        } catch (e: Exception) {
            AppLogger.d("BackupManager: encrypted backup parsing failed: ${e.message}")
        }

        // 尝试作为 ZIP 压缩的未加密 JSON 解析
        try {
            val baos = java.io.ByteArrayOutputStream()
            ZipInputStream(java.io.ByteArrayInputStream(data)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        zis.copyTo(baos)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val content = baos.toString(Charsets.UTF_8.name()).trim()
            if (content.isNotEmpty() && (content.startsWith("{") || content.startsWith("["))) {
                if (content.startsWith("{")) {
                    JSONObject(content)
                } else {
                    JSONArray(content)
                }
                AppLogger.d("BackupManager: detected unencrypted JSON backup format (ZIP compressed)")
                return content
            }
        } catch (e: Exception) {
            AppLogger.d("BackupManager: ZIP JSON parsing failed: ${e.message}")
        }

        // 尝试作为 ExportManager 加密格式解析 (salt:iv:ciphertext)
        try {
            val content = String(data, Charsets.UTF_8).trim()
            val lines = content.split("\n")
            for (line in lines) {
                val trimmedLine = line.trim()
                if (trimmedLine.isEmpty()) continue
                val parts = trimmedLine.split(":")
                if (parts.size == 3) {
                    val base64Pattern = Regex("^[A-Za-z0-9+/]+=*$")
                    if (parts.all { base64Pattern.matches(it) || it.isEmpty() }) {
                        AppLogger.d("BackupManager: detected ExportManager encrypted format (requires password)")
                        throw BackupException("检测到加密导出文件，此文件需要密码才能恢复。请使用「导入」功能并输入正确的密码来恢复数据。")
                    }
                }
            }
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            AppLogger.d("BackupManager: ExportManager format detection failed: ${e.message}")
        }

        throw BackupException("Unsupported backup format")
    }

    private fun tryDecryptEncryptedBackup(data: ByteArray): String {
        AppLogger.d("BackupManager: tryDecryptEncryptedBackup called")
        ZipInputStream(java.io.ByteArrayInputStream(data)).use { zip ->
            val entry = zip.nextEntry
            if (entry == null) {
                throw BackupException("Invalid backup file: no ZIP entry")
            }
            AppLogger.d("BackupManager: ZIP entry name=${entry.name}")

            val buffer = ByteArray(8192)
            val baos = java.io.ByteArrayOutputStream()
            var bytesRead: Int
            while (zip.read(buffer).also { bytesRead = it } != -1) {
                baos.write(buffer, 0, bytesRead)
            }
            zip.closeEntry()

            val content = baos.toByteArray()
            val contentStr = String(content, Charsets.UTF_8)

            val trimmedContent = contentStr.trim()
            if (trimmedContent.isNotEmpty() && (trimmedContent.startsWith("{") || trimmedContent.startsWith("["))) {
                AppLogger.d("BackupManager: detected unencrypted JSON backup format")
                return trimmedContent
            }

            val magicLength = ENCRYPTED_MAGIC.size
            val contentWithoutMagic = if (content.size > magicLength) {
                content.copyOfRange(magicLength, content.size)
            } else {
                content
            }
            val contentWithoutMagicStr = String(contentWithoutMagic, Charsets.UTF_8).trim()

            val lines = contentWithoutMagicStr.split("\n", limit = 2)
            if (lines.isEmpty() || lines[0].isEmpty()) {
                throw BackupException("Invalid encrypted backup structure")
            }

            val ivLine = lines[0]
            val encryptedLine = if (lines.size > 1) lines[1].trim() else ""

            if (encryptedLine.isEmpty()) {
                throw BackupException("Invalid encrypted backup structure")
            }

            val iv = Base64.decode(ivLine, Base64.NO_WRAP)
            val encryptedBytes = Base64.decode(encryptedLine, Base64.NO_WRAP)
            AppLogger.d("BackupManager: decoded IV length=${iv.size}, encryptedBytes length=${encryptedBytes.size}")

            if (iv.size != GCM_IV_LENGTH) {
                throw BackupException("Unsupported IV length: ${iv.size} bytes. Only $GCM_IV_LENGTH bytes long IV supported")
            }

            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            val decryptedBytes = cipher.doFinal(encryptedBytes)
            AppLogger.d("BackupManager: decryption successful")
            return String(decryptedBytes, Charsets.UTF_8)
        }
    }

    private fun tryParseUnencryptedBackup(data: ByteArray): String {
        // 尝试作为纯JSON解析
        try {
            val content = String(data, Charsets.UTF_8).trim()
            if (content.isNotEmpty()) {
                // 检查是否像JSON
                if (content.startsWith("{") || content.startsWith("[")) {
                    // 验证JSON格式
                    if (content.startsWith("{")) {
                        JSONObject(content)
                    } else {
                        JSONArray(content)
                    }
                    AppLogger.d("BackupManager: detected unencrypted JSON backup format (plain)")
                    return content
                }
            }
        } catch (e: Exception) {
            AppLogger.d("BackupManager: plain JSON parsing failed: ${e.message}")
        }

        // 尝试作为ZIP压缩的未加密JSON解析
        try {
            val baos = java.io.ByteArrayOutputStream()
            ZipInputStream(java.io.ByteArrayInputStream(data)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        zis.copyTo(baos)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val content = baos.toString(Charsets.UTF_8.name()).trim()
            if (content.isNotEmpty() && (content.startsWith("{") || content.startsWith("["))) {
                if (content.startsWith("{")) {
                    JSONObject(content)
                } else {
                    JSONArray(content)
                }
                AppLogger.d("BackupManager: detected unencrypted JSON backup format (ZIP compressed)")
                return content
            }
        } catch (e: Exception) {
            AppLogger.d("BackupManager: ZIP JSON parsing failed: ${e.message}")
        }

        // 尝试作为 ExportManager 加密格式解析 (salt:iv:ciphertext)
        try {
            val content = String(data, Charsets.UTF_8).trim()
            val lines = content.split("\n")
            for (line in lines) {
                val trimmedLine = line.trim()
                if (trimmedLine.isEmpty()) continue
                val parts = trimmedLine.split(":")
                if (parts.size == 3) {
                    // 验证是否像 Base64 编码
                    val base64Pattern = Regex("^[A-Za-z0-9+/]+=*$")
                    if (parts.all { base64Pattern.matches(it) || it.isEmpty() }) {
                        // 这是 ExportManager 导出的加密格式，需要密码
                        AppLogger.d("BackupManager: detected ExportManager encrypted format (requires password)")
                        throw BackupException("检测到加密导出文件，此文件需要密码才能恢复。请使用「导入」功能并输入正确的密码来恢复数据。")
                    }
                }
            }
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            AppLogger.d("BackupManager: ExportManager format detection failed: ${e.message}")
        }

        throw BackupException("Unsupported backup format")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER)
        keyStore.load(null)

        val existingKey = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingKey != null) {
            AppLogger.d("BackupManager: using existing backup encryption key")
            return existingKey.secretKey
        }
        
        AppLogger.d("BackupManager: no existing key found, generating new one")

        val keyGenerator = KeyGenerator.getInstance(
            android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )

        val builder = android.security.keystore.KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder
                .setUserAuthenticationParameters(
                    30,
                    android.security.keystore.KeyProperties.AUTH_BIOMETRIC_STRONG or
                    android.security.keystore.KeyProperties.AUTH_DEVICE_CREDENTIAL
                )
                .setInvalidatedByBiometricEnrollment(true)
        }

        val keySpec = builder.build()

        keyGenerator.init(keySpec)
        AppLogger.d("BackupManager: generated new backup encryption key with device credential binding")
        return keyGenerator.generateKey()
    }
}

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
