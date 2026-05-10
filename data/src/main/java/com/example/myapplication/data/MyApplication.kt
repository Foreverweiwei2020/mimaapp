package com.example.myapplication.data

import android.app.Application
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        setInstance(this)
        AppLogger.init(this, enableFileLogging = true)
        GestureLockManager.init(this)
        DatabaseKeyManager.init(this)
        DatabaseProvider.init(this)
        AccountManager.init()
        CategoryManager.init(this)
        ThemeManager.init(this)
        AppBiometricManager.init(this)
        SearchHistoryManager.init(this)
        BackupManager.init(this)
        FtpManager.init(this)

        // 启动远程颜色配置拉取（失败则用编译时默认色）
        // 本地测试（模拟器）: http://10.0.2.2:8080/
        // 本地测试（真机）:   http://192.168.31.236:8080/
        // 线上环境:         https://你的域名.com/yanse/
        RemoteColorManager.serverUrl = "http://192.168.31.236/yanse/index.php"
        RemoteColorManager.init(this)

        if (BackupManager.isAutoBackupEnabled) {
            AutoBackupScheduler.scheduleAutoBackup(this, BackupManager.backupIntervalHours)
        }

        setupGlobalExceptionHandler()
    }

    private fun setupGlobalExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val crashLog = buildCrashLog(thread, throwable)
            AppLogger.writeCrashLogAsync(crashLog)
            Log.e(TAG, "Unhandled exception on thread [${thread.name}]: ${throwable.message}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun buildCrashLog(thread: Thread, throwable: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            "unknown"
        }
        return buildString {
            appendLine("========== CRASH REPORT ==========")
            appendLine("Timestamp: $timestamp")
            appendLine("App Version: $versionName")
            appendLine("OS Version: ${android.os.Build.VERSION.RELEASE}")
            appendLine("Thread: ${thread.name} (id: ${thread.threadId()})")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine("StackTrace:")
            appendLine(sw.toString())
            appendLine("=================================")
        }
    }

    companion object {
        private const val TAG = "MyApplication"

        @Volatile
        private var _instance: MyApplication? = null

        val instance: MyApplication
            get() = _instance
                ?: throw IllegalStateException("MyApplication not initialized")

        @Volatile
        private var _isInitialized = false

        private fun setInstance(app: MyApplication) {
            if (_isInitialized) return
            _instance = app
            _isInitialized = true
        }
    }
}
