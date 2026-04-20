package com.example.notetakingapp.util

import android.content.Context
import android.net.Uri
import com.example.notetakingapp.R
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import com.google.api.services.drive.model.FileList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Collections

/**
 * Helper class for Google Drive synchronization
 */
class GoogleDriveSyncHelper private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: GoogleDriveSyncHelper? = null

        fun getInstance(context: Context): GoogleDriveSyncHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GoogleDriveSyncHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        const val BACKUP_FOLDER_NAME = "NoteTakingApp_Backups"
        const val BACKUP_FILE_PREFIX = "notes_backup_"
        const val BACKUP_FILE_EXTENSION = ".json"
    }

    private var driveService: Drive? = null

    /**
     * Initialize Google Drive service with OAuth credentials
     */
    suspend fun initializeDriveService(accountName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val preferencesManager = PreferencesManager.getInstance(context)
            val apiKey = preferencesManager.getGoogleDriveApiKey()
            val apiSecret = preferencesManager.getGoogleDriveApiSecret()

            if (apiKey.isEmpty()) {
                return@withContext false
            }

            // Create credential using API key
            val credential = GoogleAccountCredential.usingOAuth2(
                context,
                Collections.singleton(DriveScopes.DRIVE_FILE)
            ).apply {
                selectedAccountName = accountName
            }

            // Build Drive service
            driveService = Drive.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential
            ).apply {
                applicationName = context.getString(R.string.google_drive_app_name)
            }.build()

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Create backup folder in Google Drive if it doesn't exist
     */
    suspend fun createBackupFolder(): String? = withContext(Dispatchers.IO) {
        try {
            val service = driveService ?: return@withContext null

            // Search for existing folder
            val query = "name='$BACKUP_FOLDER_NAME' and mimeType='application/vnd.google-apps.folder' and trashed=false"
            val result = service.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name)")
                .execute()

            val files = result.files
            if (files != null && files.isNotEmpty()) {
                return@withContext files[0].id
            }

            // Create new folder
            val folderMetadata = File().apply {
                name = BACKUP_FOLDER_NAME
                mimeType = "application/vnd.google-apps.folder"
            }

            val folder = service.files().create(folderMetadata)
                .setFields("id")
                .execute()

            folder.id
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Upload backup file to Google Drive
     */
    suspend fun uploadBackup(backupData: ByteArray, fileName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val service = driveService ?: return@withContext false

            // Get or create backup folder
            val folderId = createBackupFolder() ?: return@withContext false

            // Create file metadata
            val fileMetadata = File().apply {
                name = fileName
                parents = listOf(folderId)
                mimeType = "application/json"
            }

            // Upload file
            val outputStream = ByteArrayOutputStream()
            outputStream.write(backupData)

            val inputStream = outputStream.toByteArray().inputStream()

            service.files().create(fileMetadata)
                .setFields("id")
                .execute()

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * List all backup files in Google Drive
     */
    suspend fun listBackups(): List<BackupInfo> = withContext(Dispatchers.IO) {
        val backups = mutableListOf<BackupInfo>()
        try {
            val service = driveService ?: return@withContext backups

            val folderId = createBackupFolder() ?: return@withContext backups

            val query = "'$folderId' in parents and name contains '$BACKUP_FILE_PREFIX' and trashed=false"
            val result = service.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name, createdTime, size)")
                .setOrderBy("createdTime desc")
                .execute()

            val files = result.files
            if (files != null) {
                for (file in files) {
                    backups.add(
                        BackupInfo(
                            id = file.id ?: "",
                            name = file.name ?: "",
                            createdTime = file.createdTime?.value ?: 0,
                            size = file.size?.toLong() ?: 0L
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        backups
    }

    /**
     * Download backup file from Google Drive
     */
    suspend fun downloadBackup(fileId: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val service = driveService ?: return@withContext null

            val outputStream = ByteArrayOutputStream()
            service.files().get(fileId)
                .executeMediaAndDownloadTo(outputStream)

            outputStream.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Delete backup file from Google Drive
     */
    suspend fun deleteBackup(fileId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val service = driveService ?: return@withContext false

            service.files().delete(fileId).execute()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Sync notes to Google Drive
     */
    suspend fun syncNotes(backupData: ByteArray): SyncResult = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            val fileName = "${BACKUP_FILE_PREFIX}${timestamp}${BACKUP_FILE_EXTENSION}"

            val success = uploadBackup(backupData, fileName)

            if (success) {
                // Update last backup time
                val preferencesManager = PreferencesManager.getInstance(context)
                preferencesManager.updateLastBackupTime(timestamp)

                SyncResult.Success(fileName)
            } else {
                SyncResult.Error(context.getString(R.string.failed_to_upload_backup))
            }
        } catch (e: Exception) {
            SyncResult.Error(e.message ?: context.getString(R.string.unknown_error))
        }
    }

    /**
     * Check if Google Drive is configured
     */
    suspend fun isConfigured(): Boolean {
        val preferencesManager = PreferencesManager.getInstance(context)
        val apiKey = preferencesManager.getGoogleDriveApiKey()
        return apiKey.isNotEmpty()
    }

    /**
     * Test connection to Google Drive
     */
    suspend fun testConnection(): Boolean = withContext(Dispatchers.IO) {
        try {
            // Try to list files as a simple connection test
            val service = driveService ?: return@withContext false
            val result = service.files().list()
                .setPageSize(1)
                .setFields("files(id)")
                .execute()
            result != null
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Data class for backup information
     */
    data class BackupInfo(
        val id: String,
        val name: String,
        val createdTime: Long,
        val size: Long
    )

    /**
     * Sealed class for sync results
     */
    sealed class SyncResult {
        data class Success(val fileName: String) : SyncResult()
        data class Error(val message: String) : SyncResult()
    }
}
