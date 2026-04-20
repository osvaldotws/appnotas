package com.example.notetakingapp.util

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.notetakingapp.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Background worker for automatic note backups
 * Runs periodically based on user preferences (daily/weekly/monthly)
 */
class AutoBackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AutoBackupWorker"
        const val WORK_NAME = "auto_backup_work"
        
        // Unique work name for periodic backups
        const val PERIODIC_WORK_NAME = "periodic_auto_backup"
    }

    private val preferencesManager = PreferencesManager.getInstance(applicationContext)
    private val database = AppDatabase.getDatabase(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting auto-backup...")

            // Check if auto-backup is enabled
            if (!preferencesManager.isAutoBackupEnabled()) {
                Log.d(TAG, "Auto-backup is disabled")
                return@withContext Result.success()
            }

            // Get all active notes
            val notes = database.noteDao().getAllNotesSync()
            val categories = database.categoryDao().getAllCategoriesSync()
            val tags = database.tagDao().getAllTagsSync()

            if (notes.isEmpty()) {
                Log.d(TAG, "No notes to backup")
                return@withContext Result.success()
            }

            // Export notes to JSON using existing export structure
            val exportData = com.example.notetakingapp.util.NoteExportData(
                notes = notes,
                categories = categories,
                tags = tags,
                exportDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                    .format(java.util.Date()),
                version = applicationContext.packageManager.getPackageInfo(
                    applicationContext.packageName, 0
                ).versionName ?: "1.1.0"
            )

            // Convert to JSON
            val gson = com.google.gson.GsonBuilder()
                .setPrettyPrinting()
                .create()
            val jsonData = gson.toJson(exportData)

            // Save to internal storage as backup
            val backupFileName = "auto_backup_${System.currentTimeMillis()}.json"
            val backupFile = java.io.File(applicationContext.filesDir, "backups/$backupFileName")
            
            // Create backups directory if it doesn't exist
            backupFile.parentFile?.mkdirs()

            // Write backup file
            backupFile.writeText(jsonData)
            
            Log.d(TAG, "Backup saved to: ${backupFile.absolutePath}")

            // Update last backup timestamp
            preferencesManager.updateLastBackupTime(System.currentTimeMillis())

            // Clean up old backups (keep only last 10)
            cleanupOldBackups()

            Log.d(TAG, "Auto-backup completed successfully")
            Result.success()

        } catch (e: Exception) {
            Log.e(TAG, "Auto-backup failed", e)
            Result.retry()
        }
    }

    /**
     * Clean up old backup files, keeping only the most recent ones
     */
    private fun cleanupOldBackups(maxBackups: Int = 10) {
        try {
            val backupsDir = java.io.File(applicationContext.filesDir, "backups")
            if (!backupsDir.exists()) return

            val backupFiles = backupsDir.listFiles { file ->
                file.name.endsWith(".json") && file.name.startsWith("auto_backup_")
            } ?: return

            if (backupFiles.size > maxBackups) {
                // Sort by last modified time (oldest first)
                val sortedFiles = backupFiles.sortedBy { it.lastModified() }
                
                // Delete oldest files
                val filesToDelete = sortedFiles.take(backupFiles.size - maxBackups)
                filesToDelete.forEach { file ->
                    if (file.delete()) {
                        Log.d(TAG, "Deleted old backup: ${file.name}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up old backups", e)
        }
    }
}
