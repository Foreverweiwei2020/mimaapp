package com.example.myapplication.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private const val EXPORT_FILE_NAME = "accounts_export.json"
private const val ENCRYPTED_EXPORT_FILE_NAME = "accounts_export_secure.json"
private const val EXPORT_FORMAT_VERSION = 2
private const val ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding"
private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
private const val KEY_LENGTH = 256
private const val SALT_LENGTH = 16
private const val IV_LENGTH = 12
private const val GCM_TAG_LENGTH = 128
private const val ITERATION_COUNT = 100000

object ExportManager {

    data class ExportOptions(
        val encrypt: Boolean = false,
        val password: String? = null
    )

    private fun buildExportJson(accounts: List<Account>): JSONObject {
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

        return JSONObject().apply {
            put("version", EXPORT_FORMAT_VERSION)
            put("timestamp", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date()) as String)
            put("accounts", jsonArray)
        }
    }

    private fun buildSecureExportJson(accounts: List<Account>): JSONObject {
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

        return JSONObject().apply {
            put("version", EXPORT_FORMAT_VERSION)
            put("timestamp", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date()) as String)
            put("encrypted", true)
            put("accounts", jsonArray)
            put("securityNotice", "此文件已加密，需要密码才能查看内容")
        }
    }

    private fun encryptWithPassword(jsonString: String, password: String): ByteArray {
        val salt = ByteArray(SALT_LENGTH).also {
            java.security.SecureRandom().nextBytes(it)
        }
        val iv = ByteArray(IV_LENGTH).also {
            java.security.SecureRandom().nextBytes(it)
        }

        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH)
        val secretKey = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")

        val cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val encryptedBytes = cipher.doFinal(jsonString.toByteArray(Charsets.UTF_8))

        val outputStream = java.io.ByteArrayOutputStream()
        outputStream.write(Base64.encode(salt, Base64.NO_WRAP))
        outputStream.write(":".toByteArray(Charsets.UTF_8))
        outputStream.write(Base64.encode(iv, Base64.NO_WRAP))
        outputStream.write(":".toByteArray(Charsets.UTF_8))
        outputStream.write(Base64.encode(encryptedBytes, Base64.NO_WRAP))
        return outputStream.toByteArray()
    }

    private fun decryptWithPassword(encryptedData: ByteArray, password: String): String {
        val content = String(encryptedData, Charsets.UTF_8)
        val parts = content.split(":")
        if (parts.size < 3) {
            val lines = content.split("\n")
            if (lines.size < 3) {
                throw ExportException("加密文件格式无效")
            }
            return decryptWithPasswordLegacy(encryptedData, password)
        }

        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipherText = Base64.decode(parts[2], Base64.NO_WRAP)

        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH)
        val secretKey = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")

        val cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val decryptedBytes = cipher.doFinal(cipherText)
        return String(decryptedBytes, Charsets.UTF_8)
    }

    private fun decryptWithPasswordLegacy(encryptedData: ByteArray, password: String): String {
        val lines = String(encryptedData, Charsets.UTF_8).split("\n")
        if (lines.size < 3) {
            throw ExportException("加密文件格式无效")
        }

        val salt = Base64.decode(lines[0], Base64.NO_WRAP)
        val iv = Base64.decode(lines[1], Base64.NO_WRAP)
        val cipherText = Base64.decode(lines[2], Base64.NO_WRAP)

        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH)
        val secretKey = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")

        val cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val decryptedBytes = cipher.doFinal(cipherText)
        return String(decryptedBytes, Charsets.UTF_8)
    }

    suspend fun exportToJson(context: Context, uri: Uri, options: ExportOptions = ExportOptions()): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val accounts = AccountManager.accountsFlow.value

            if (accounts.isEmpty()) {
                return@withContext Result.failure(ExportException("没有账号数据可导出"))
            }

            val outputBytes: ByteArray
            val securityWarning: String

            if (options.encrypt && options.password != null) {
                AppLogger.i("ExportManager: exporting ${accounts.size} accounts with password encryption")
                val jsonObject = buildSecureExportJson(accounts)
                outputBytes = encryptWithPassword(jsonObject.toString(2), options.password)
                securityWarning = "安全导出"
            } else {
                AppLogger.i("ExportManager: exporting ${accounts.size} accounts (unencrypted)")
                val jsonObject = buildExportJson(accounts)
                outputBytes = jsonObject.toString(2).toByteArray(Charsets.UTF_8)
                securityWarning = "未加密导出 - 文件包含明文密码！"
            }

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(outputBytes)
            } ?: throw ExportException("无法打开输出文件")

            AppLogger.i("ExportManager: export completed - $securityWarning")
            Result.success(Unit)
        } catch (e: ExportException) {
            AppLogger.e("ExportManager: export failed", e)
            Result.failure(e)
        } catch (e: Exception) {
            AppLogger.e("ExportManager: unexpected error during export", e)
            Result.failure(ExportException("导出失败：${e.message}", e))
        }
    }

    fun getFileName(encrypted: Boolean = false): String {
        return if (encrypted) ENCRYPTED_EXPORT_FILE_NAME else EXPORT_FILE_NAME
    }

    fun getFileNameForOptions(options: ExportOptions): String {
        return if (options.encrypt) ENCRYPTED_EXPORT_FILE_NAME else EXPORT_FILE_NAME
    }

    suspend fun exportToJsonBytes(options: ExportOptions): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val accounts = AccountManager.accountsFlow.value

            if (accounts.isEmpty()) {
                return@withContext Result.failure(ExportException("没有账号数据可导出"))
            }

            if (options.encrypt && options.password != null) {
                val jsonObject = buildSecureExportJson(accounts)
                Result.success(encryptWithPassword(jsonObject.toString(2), options.password))
            } else {
                val jsonObject = buildExportJson(accounts)
                Result.success(jsonObject.toString(2).toByteArray(Charsets.UTF_8))
            }
        } catch (e: Exception) {
            AppLogger.e("ExportManager: failed to generate export bytes", e)
            Result.failure(ExportException("生成导出数据失败：${e.message}", e))
        }
    }

    fun decryptExport(encryptedData: ByteArray, password: String): Result<String> {
        return try {
            val jsonString = decryptWithPassword(encryptedData, password)
            Result.success(jsonString)
        } catch (e: Exception) {
            AppLogger.e("ExportManager: decryption failed - invalid password or corrupted file", e)
            Result.failure(ExportException("解密失败：密码错误或文件已损坏", e))
        }
    }

    fun isEncryptedExport(data: ByteArray): Boolean {
        return try {
            val firstLine = String(data, Charsets.UTF_8).split("\n").firstOrNull() ?: ""
            // Base64编码的salt是16字节，编码后是22-24字符（无padding）或24字符（标准Base64）
            // 如果第一行是22-24个Base64字符，很可能是加密导出
            val base64Pattern = Regex("^[A-Za-z0-9+/]+=*$")
            base64Pattern.matches(firstLine) && firstLine.length in 22..24
        } catch (e: Exception) {
            false
        }
    }
}

class ExportException(message: String, cause: Throwable? = null) : Exception(message, cause)
