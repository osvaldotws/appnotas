package com.example.notetakingapp.util

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Helper class to schedule and manage automatic backups using WorkManager
 */
class BackupScheduler private constructor(private val context: Context) {

    companion object {
        private const val TAG = "BackupScheduler"
        
        @Volatile
        private var INSTANCE: BackupScheduler? = null

        fun getInstance(context: Context): BackupScheduler {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BackupScheduler(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val workManager = WorkManager.getInstance(context)
    private val preferencesManager = PreferencesManager.getInstance(context)

    /**
     * Schedule periodic backup based on user preferences
     */
    fun scheduleAutoBackup() {
        try {
            // Check if auto-backup is enabled (use blocking version for non-suspend context)
            val autoBackupEnabled = kotlinx.coroutines.runBlocking {
                preferencesManager.isAutoBackupEnabled()
            }
            if (!autoBackupEnabled) {
                cancelAutoBackup()
                Log.d(TAG, "Auto-backup cancelled (disabled by user)")
                return
            }

            // Get backup frequency from preferences
            val frequency = preferencesManager.getAutoBackupFrequencyBlocking()
            
            // Calculate interval based on frequency
            val (interval, timeUnit) = when (frequency) {
                "daily" -> 24L to TimeUnit.HOURS
                "weekly" -> 7L to TimeUnit.DAYS
                "monthly" -> 30L to TimeUnit.DAYS
                else -> 24L to TimeUnit.HOURS // Default to daily
            }

            // Create constraints for the backup work
            // - Requires network connection (for potential cloud sync)
            // - Not battery sensitive
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(false)
                .build()

            // Build periodic work request with initial delay
            val workRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(
                repeatInterval = interval,
                repeatIntervalTimeUnit = timeUnit
            )
                .setConstraints(constraints)
                .addTag(AutoBackupWorker.WORK_NAME)
                .build()

            // Enqueue unique periodic work (replaces any existing work with same name)
            workManager.enqueueUniquePeriodicWork(
                AutoBackupWorker.PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )

            Log.d(TAG, "Auto-backup scheduled: every $interval ${timeUnit.name.lowercase()}")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule auto-backup", e)
        }
    }

    /**
     * Cancel all scheduled backups
     */
    fun cancelAutoBackup() {
        try {
            workManager.cancelUniqueWork(AutoBackupWorker.PERIODIC_WORK_NAME)
            Log.d(TAG, "Auto-backup cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel auto-backup", e)
        }
    }

    /**
     * Trigger an immediate one-time backup
     */
    fun triggerImmediateBackup() {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = androidx.work.OneTimeWorkRequestBuilder<AutoBackupWorker>()
                .setConstraints(constraints)
                .addTag("immediate_backup")
                .build()

            workManager.enqueue(workRequest)
            Log.d(TAG, "Immediate backup triggered")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to trigger immediate backup", e)
        }
    }

    /**
     * Check if backup is currently scheduled
     */
    suspend fun isBackupScheduled(): Boolean {
        return try {
            val workInfosFuture = workManager.getWorkInfosForUniqueWork(AutoBackupWorker.PERIODIC_WORK_NAME)
            val workInfos = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                workInfosFuture.get() // Blocking get, but in IO dispatcher
            }
            workInfos.any { !it.state.isFinished }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check backup status", e)
            false
        }
    }
}
