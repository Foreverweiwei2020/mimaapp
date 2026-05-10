package com.example.myapplication.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val AUTO_BACKUP_WORK_NAME = "auto_backup_work"

object AutoBackupScheduler {
    private var isScheduled = false
    private val backupMutex = Mutex()

    fun getBackupMutex(): Mutex = backupMutex

    fun scheduleAutoBackup(context: Context, intervalHours: Int) {
        if (!BackupManager.isAutoBackupEnabled) {
            cancelAutoBackup(context)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val workRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            intervalHours.toLong(),
            TimeUnit.HOURS
        )
            .addTag(AUTO_BACKUP_WORK_NAME)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AUTO_BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
        isScheduled = true
        AppLogger.i("AutoBackupScheduler: scheduled auto backup every $intervalHours hours")
    }

    fun cancelAutoBackup(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(AUTO_BACKUP_WORK_NAME)
        isScheduled = false
        AppLogger.i("AutoBackupScheduler: cancelled auto backup")
    }

    fun isScheduled(): Boolean = isScheduled
}

class AutoBackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val mutex = AutoBackupScheduler.getBackupMutex()

        if (!mutex.tryLock()) {
            AppLogger.i("AutoBackupWorker: backup already in progress, skipping")
            return@withContext Result.success()
        }

        try {
            AppLogger.i("AutoBackupWorker: starting auto backup...")

            val accounts = AccountManager.accountsFlow.value
            if (accounts.isEmpty()) {
                AppLogger.i("AutoBackupWorker: no accounts to backup, skipping")
                return@withContext Result.success()
            }

            val result = BackupManager.performBackupInternal()
            if (result.isSuccess) {
                AppLogger.i("AutoBackupWorker: auto backup completed successfully")
                Result.success()
            } else {
                AppLogger.e("AutoBackupWorker: auto backup failed: ${result.exceptionOrNull()?.message}")
                Result.retry()
            }
        } catch (e: Exception) {
            AppLogger.e("AutoBackupWorker: auto backup failed", e)
            Result.retry()
        } finally {
            mutex.unlock()
        }
    }
}
