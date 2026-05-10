package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

object AppLogger {
    private const val TAG = "PasswordManager"
    private const val LOG_FILE_NAME = "app_debug.log"
    private const val MAX_LOG_SIZE_BYTES = 2 * 1024 * 1024

    private val timestampFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    private val crashTimestampFormatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    private var logFile: File? = null
    private var isFileLoggingEnabled = false

    private val loggerScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val writeQueue = ConcurrentLinkedQueue<String>()
    private var writerJob: Job? = null

    private var contextRef: Context? = null

    private data class SensitivePattern(
        val regex: Regex,
        val replacement: String,
        val description: String
    )

    private val sensitivePatterns = listOf(
        // JSON格式: "password": "value" 或 "password" : "value"
        SensitivePattern(
            Regex("(?i)(\"\\s*(?:password|pwd|passwd|secret|token|auth|credential|api_key|apikey|bearer|authorization|access_token|refresh_token|client_secret|private_key|ssn|credit_card|card_number|cvv|pin|security_code)\\s*\"\\s*:\\s*)\"[^\"]{0,500}\""),
            "$1\"***REDACTED***\"",
            "JSON password field"
        ),
        // 键=值格式 (无引号值): password=abc123
        SensitivePattern(
            Regex("(?i)((?:password|pwd|passwd|secret|token|auth|credential|api_key|apikey|bearer|authorization|access_token|refresh_token|client_secret|private_key|ssn|credit_card|card_number|cvv|pin|security_code)\\s*[=:]\\s*)[^\\s,\"'&]{1,500}"),
            "${'$'}1***REDACTED***",
            "key=value"
        ),
        // 键 值格式 (空格分隔): password abc123
        SensitivePattern(
            Regex("(?i)((?:password|pwd|passwd|secret|token|auth|credential|api_key|apikey|bearer|authorization|access_token|refresh_token|client_secret)\\s+)[^\\s,\"'&]{1,500}"),
            "$1***REDACTED***",
            "key value"
        ),
        // Base64编码的密钥 (40-64字符的可疑Base64字符串)
        SensitivePattern(
            Regex("(?i)([?&](?:api_key|apikey|token|secret|auth|authorization|bearer)\\s*[=:]\\s*)[A-Za-z0-9+/]{40,128}(?=[\\s&\"']|$)"),
            "$1***REDACTED***",
            "URL API key"
        ),
        // Bearer token格式
        SensitivePattern(
            Regex("(?i)(Bearer\\s+)[A-Za-z0-9+/._-]{20,200}"),
            "$1***REDACTED***",
            "Bearer token"
        ),
        // 信用卡格式
        SensitivePattern(
            Regex("\\b(?:\\d{4}[- ]?){3}\\d{4}\\b"),
            "****-****-****-****",
            "Credit card number"
        ),
        // 社会安全号码格式 (美国)
        SensitivePattern(
            Regex("\\b\\d{3}[-]?\\d{2}[-]?\\d{4}\\b"),
            "***-**-****",
            "SSN"
        )
    )

    fun init(context: Context, enableFileLogging: Boolean = false) {
        contextRef = context.applicationContext
        if (enableFileLogging) {
            logFile = File(context.filesDir, LOG_FILE_NAME)
            isFileLoggingEnabled = true
            startBatchWriter()
        }
    }

    fun d(message: String, tag: String = TAG) {
        log(Level.DEBUG, tag, message)
    }

    fun i(message: String, tag: String = TAG) {
        log(Level.INFO, tag, message)
    }

    fun w(message: String, tag: String = TAG) {
        log(Level.WARN, tag, message)
    }

    fun e(message: String, throwable: Throwable? = null, tag: String = TAG) {
        val fullMessage = if (throwable != null) {
            "$message\n${getStackTraceString(throwable)}"
        } else {
            message
        }
        log(Level.ERROR, tag, fullMessage)
    }

    private fun redactSensitiveData(message: String): String {
        var result = message

        for (pattern in sensitivePatterns) {
            result = pattern.regex.replace(result) { matchResult ->
                if (matchResult.groups.size > 1 && matchResult.groups[1] != null) {
                    val firstGroup = matchResult.groups[1]!!.value
                    pattern.replacement.replace("\$1", firstGroup)
                } else {
                    pattern.replacement
                }
            }
        }

        return result
    }

    private fun log(level: Level, tag: String, message: String) {
        val redactedMessage = redactSensitiveData(message)
        val timestamp = formatTimestamp(System.currentTimeMillis())
        val formatted = "[$timestamp] [${level.name}] [$tag] $redactedMessage"

        when (level) {
            Level.DEBUG -> Log.d(tag, redactedMessage)
            Level.INFO -> Log.i(tag, redactedMessage)
            Level.WARN -> Log.w(tag, redactedMessage)
            Level.ERROR -> Log.e(tag, redactedMessage)
        }

        if (isFileLoggingEnabled) {
            writeQueue.offer(formatted)
        }
    }

    private val isWriting = AtomicBoolean(false)

    private const val BATCH_SIZE = 50
    private const val FLUSH_INTERVAL_MS = 500L
    private const val MAX_QUEUE_SIZE = 1000
    private const val MAX_WRITE_TIME_MS = 2000L

    private fun startBatchWriter() {
        if (writerJob?.isActive == true) return
        writerJob = loggerScope.launch {
            while (isActive) {
                delay(FLUSH_INTERVAL_MS)
                try {
                    drainQueueBatched()
                } catch (e: Exception) {
                    Log.e(TAG, "drainQueueBatched threw unexpectedly", e)
                }
            }
        }
    }

    /**
     * 停止后台写入协程，并在退出前排空队列。
     * 适合在 Application.onTrimMemory() 或组件销毁时调用。
     */
    fun shutdown() {
        writerJob?.cancel()
        writerJob = null
        // 最终排空队列，确保剩余日志写入文件
        drainQueueBatched()
    }

    private fun drainQueueBatched() {
        if (!isWriting.compareAndSet(false, true)) return
        try {
            val file = logFile ?: return
            val batch = ArrayList<String>(BATCH_SIZE)
            var dropped = 0
            while (batch.size < BATCH_SIZE) {
                val msg = writeQueue.poll() ?: break
                batch.add(msg)
            }
            while (writeQueue.size > MAX_QUEUE_SIZE) {
                writeQueue.poll()
                dropped++
            }
            if (batch.isEmpty()) {
                if (dropped > 0) Log.w(TAG, "Log queue overflow: $dropped messages dropped")
                return
            }

            try {
                if (file.length() > MAX_LOG_SIZE_BYTES) {
                    rotateLog()
                }
                val startTime = System.currentTimeMillis()
                FileWriter(file, true).use { writer ->
                    for (msg in batch) {
                        writer.appendLine(msg)
                        if (System.currentTimeMillis() - startTime > MAX_WRITE_TIME_MS) {
                            Log.w(TAG, "Log write timeout, truncating batch at ${batch.indexOf(msg)}")
                            break
                        }
                    }
                }
                if (dropped > 0) Log.w(TAG, "Log queue overflow: $dropped messages dropped")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to write logs to file", e)
            }
        } finally {
            isWriting.set(false)
        }
    }

    private fun rotateLog() {
        try {
            val file = logFile ?: return
            val rotatedFile = File(file.parent, "${file.name}.old")
            if (rotatedFile.exists()) rotatedFile.delete()
            file.renameTo(rotatedFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to rotate log file", e)
        }
    }

    fun getLogContents(): String {
        return try {
            logFile?.readText(Charsets.UTF_8) ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read log file", e)
            ""
        }
    }

    fun clearLogs() {
        loggerScope.launch {
            try {
                logFile?.delete()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to clear log file", e)
            }
        }
    }

    private fun formatTimestamp(time: Long): String = timestampFormatter.format(Date(time))

    private fun getStackTraceString(t: Throwable): String {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        t.printStackTrace(pw)
        return sw.toString()
    }

    fun writeCrashLogAsync(crashLog: String) {
        loggerScope.launch {
            try {
                val ctx = contextRef ?: return@launch
                val crashDir = File(ctx.filesDir, "crash_logs")
                if (!crashDir.exists() && !crashDir.mkdirs()) {
                    Log.w(TAG, "Failed to create crash log directory: ${crashDir.absolutePath}")
                    val fallbackFile = File(ctx.filesDir, "crash_${System.currentTimeMillis()}.log")
                    FileWriter(fallbackFile, false).use { it.write(redactSensitiveData(crashLog)) }
                    return@launch
                }
                val timestamp = crashTimestampFormatter.format(Date())
                val crashFile = File(crashDir, "crash_$timestamp.log")
                val redactedLog = redactSensitiveData(crashLog)
                FileWriter(crashFile, false).use { it.write(redactedLog) }
            } catch (_: Exception) {
            }
        }
    }

    private enum class Level {
        DEBUG, INFO, WARN, ERROR
    }
}
