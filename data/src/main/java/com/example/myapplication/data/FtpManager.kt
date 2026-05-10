package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException

private const val FTP_PREFS_NAME = "ftp_prefs_encrypted"

object FtpManager {
    private lateinit var prefs: SharedPreferences
    private lateinit var appContext: Context

    const val KEY_FTP_ENABLED = "ftp_enabled"
    const val KEY_FTP_HOST = "ftp_host"
    const val KEY_FTP_PORT = "ftp_port"
    const val KEY_FTP_USERNAME = "ftp_username"
    const val KEY_FTP_PASSWORD = "ftp_password"
    const val KEY_FTP_REMOTE_PATH = "ftp_remote_path"

    const val DEFAULT_PORT = 21

    fun init(context: Context) {
        appContext = context.applicationContext
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            context,
            FTP_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var isFtpEnabled: Boolean
        get() = prefs.getBoolean(KEY_FTP_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_FTP_ENABLED, value).apply()

    var ftpHost: String
        get() = prefs.getString(KEY_FTP_HOST, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FTP_HOST, value).apply()

    var ftpPort: Int
        get() = prefs.getInt(KEY_FTP_PORT, DEFAULT_PORT)
        set(value) = prefs.edit().putInt(KEY_FTP_PORT, value).apply()

    var ftpUsername: String
        get() = prefs.getString(KEY_FTP_USERNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FTP_USERNAME, value).apply()

    var ftpPassword: String
        get() = prefs.getString(KEY_FTP_PASSWORD, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FTP_PASSWORD, value).apply()

    var ftpRemotePath: String
        get() = prefs.getString(KEY_FTP_REMOTE_PATH, "/") ?: "/"
        set(value) = prefs.edit().putString(KEY_FTP_REMOTE_PATH, value).apply()

    fun isConfigured(): Boolean {
        return ftpHost.isNotBlank() && ftpUsername.isNotBlank()
    }

    suspend fun uploadFile(localFile: File): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(FtpException("FTP未配置"))
        }

        val ftpClient = FTPClient()
        ftpClient.connectTimeout = 15000
        ftpClient.controlKeepAliveTimeout = 60
        try {
            AppLogger.i("FtpManager: connecting to ${ftpHost}:${ftpPort}")

            ftpClient.connect(ftpHost, ftpPort)

            val reply = ftpClient.replyCode
            if (!FTPReply.isPositiveCompletion(reply)) {
                return@withContext Result.failure(FtpException("连接服务器失败: $reply"))
            }

            if (!ftpClient.login(ftpUsername, ftpPassword)) {
                return@withContext Result.failure(FtpException("登录失败，请检查用户名和密码"))
            }

            ftpClient.enterLocalPassiveMode()
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE)

            val remoteDir = ftpRemotePath.trimEnd('/')
            val dirs = remoteDir.split("/").filter { it.isNotBlank() }

            var currentPath = "/"
            for (dir in dirs) {
                currentPath += "$dir/"
                if (!ftpClient.changeWorkingDirectory(currentPath)) {
                    if (!ftpClient.makeDirectory(currentPath)) {
                        AppLogger.w("FtpManager: directory may already exist: $currentPath")
                    }
                }
            }

            if (remoteDir.isNotEmpty()) {
                ftpClient.changeWorkingDirectory("/$remoteDir")
            }

            val remoteFileName = localFile.name
            FileInputStream(localFile).use { input ->
                if (!ftpClient.storeFile(remoteFileName, input)) {
                    return@withContext Result.failure(FtpException("上传文件失败"))
                }
            }

            val remotePath = if (remoteDir.isEmpty()) remoteFileName else "$remoteDir/$remoteFileName"
            AppLogger.i("FtpManager: uploaded successfully to $remotePath")

            Result.success(remotePath)

        } catch (e: SocketTimeoutException) {
            AppLogger.e("FtpManager: connection timeout", e)
            Result.failure(FtpException("连接超时，请检查网络", e))
        } catch (e: IOException) {
            AppLogger.e("FtpManager: upload failed", e)
            Result.failure(FtpException("网络错误: ${e.message}", e))
        } catch (e: Exception) {
            AppLogger.e("FtpManager: upload failed", e)
            Result.failure(FtpException("上传失败: ${e.message}", e))
        } finally {
            try {
                if (ftpClient.isConnected) {
                    ftpClient.logout()
                    ftpClient.disconnect()
                }
            } catch (e: Exception) {
                AppLogger.e("FtpManager: error disconnecting", e)
            }
        }
    }

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(FtpException("FTP未配置"))
        }

        val ftpClient = FTPClient()
        ftpClient.connectTimeout = 15000
        try {
            ftpClient.connect(ftpHost, ftpPort)

            if (!FTPReply.isPositiveCompletion(ftpClient.replyCode)) {
                return@withContext Result.failure(FtpException("无法连接到服务器"))
            }

            if (!ftpClient.login(ftpUsername, ftpPassword)) {
                return@withContext Result.failure(FtpException("用户名或密码错误"))
            }

            val remoteDir = ftpRemotePath.trimEnd('/')
            if (remoteDir.isNotEmpty()) {
                if (!ftpClient.changeWorkingDirectory(remoteDir)) {
                    if (!ftpClient.makeDirectory(remoteDir)) {
                        return@withContext Result.failure(FtpException("远程目录不存在且无法创建"))
                    }
                }
            }

            Result.success("连接成功")
        } catch (e: SocketTimeoutException) {
            Result.failure(FtpException("连接超时，请检查网络"))
        } catch (e: IOException) {
            Result.failure(FtpException("连接失败: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(FtpException("测试失败: ${e.message}"))
        } finally {
            try {
                if (ftpClient.isConnected) {
                    ftpClient.logout()
                    ftpClient.disconnect()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    fun clearConfig() {
        prefs.edit().clear().apply()
    }

    data class RemoteFile(
        val name: String,
        val size: Long,
        val timestamp: Long,
        val isDirectory: Boolean
    )

    suspend fun listRemoteFiles(): Result<List<RemoteFile>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(FtpException("FTP未配置"))
        }

        val ftpClient = FTPClient()
        ftpClient.connectTimeout = 15000
        try {
            ftpClient.connect(ftpHost, ftpPort)

            if (!FTPReply.isPositiveCompletion(ftpClient.replyCode)) {
                return@withContext Result.failure(FtpException("无法连接到服务器"))
            }

            if (!ftpClient.login(ftpUsername, ftpPassword)) {
                return@withContext Result.failure(FtpException("登录失败"))
            }

            ftpClient.enterLocalPassiveMode()
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE)

            val remoteDir = ftpRemotePath.trimEnd('/')
            if (remoteDir.isNotEmpty()) {
                ftpClient.changeWorkingDirectory(remoteDir)
            }

            val files = mutableListOf<RemoteFile>()
            val fileList = ftpClient.listFiles()

            for (file in fileList) {
                if (!file.name.equals(".") && !file.name.equals("..")) {
                    files.add(
                        RemoteFile(
                            name = file.name,
                            size = file.size,
                            timestamp = file.timestamp.timeInMillis,
                            isDirectory = file.isDirectory
                        )
                    )
                }
            }

            Result.success(files.sortedByDescending { it.timestamp })

        } catch (e: SocketTimeoutException) {
            Result.failure(FtpException("连接超时，请检查网络"))
        } catch (e: IOException) {
            Result.failure(FtpException("列出文件失败: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(FtpException("操作失败: ${e.message}"))
        } finally {
            try {
                if (ftpClient.isConnected) {
                    ftpClient.logout()
                    ftpClient.disconnect()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    suspend fun downloadFile(remoteFileName: String, localFile: File): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(FtpException("FTP未配置"))
        }

        val ftpClient = FTPClient()
        ftpClient.connectTimeout = 15000
        try {
            ftpClient.connect(ftpHost, ftpPort)

            if (!FTPReply.isPositiveCompletion(ftpClient.replyCode)) {
                return@withContext Result.failure(FtpException("无法连接到服务器"))
            }

            if (!ftpClient.login(ftpUsername, ftpPassword)) {
                return@withContext Result.failure(FtpException("登录失败"))
            }

            ftpClient.enterLocalPassiveMode()
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE)

            val remoteDir = ftpRemotePath.trimEnd('/')
            if (remoteDir.isNotEmpty()) {
                ftpClient.changeWorkingDirectory(remoteDir)
            }

            FileOutputStream(localFile).use { output ->
                if (!ftpClient.retrieveFile(remoteFileName, output)) {
                    return@withContext Result.failure(FtpException("下载文件失败"))
                }
            }

            AppLogger.i("FtpManager: downloaded $remoteFileName to ${localFile.absolutePath}")
            Result.success(localFile.absolutePath)

        } catch (e: SocketTimeoutException) {
            AppLogger.e("FtpManager: download timeout", e)
            Result.failure(FtpException("下载超时，请检查网络", e))
        } catch (e: IOException) {
            AppLogger.e("FtpManager: download failed", e)
            Result.failure(FtpException("网络错误: ${e.message}", e))
        } catch (e: Exception) {
            AppLogger.e("FtpManager: download failed", e)
            Result.failure(FtpException("下载失败: ${e.message}", e))
        } finally {
            try {
                if (ftpClient.isConnected) {
                    ftpClient.logout()
                    ftpClient.disconnect()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}

class FtpException(message: String, cause: Throwable? = null) : Exception(message, cause)
