package com.example.notetakingapp.util

import android.content.Context
import android.util.Log
import com.example.notetakingapp.data.local.SmartFolderDao
import com.example.notetakingapp.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SmartFolderHelper"

/**
 * Helper class for managing smart folders and filtering notes
 */
class SmartFolderHelper private constructor(
    private val context: Context,
    private val smartFolderDao: SmartFolderDao,
    private val noteDao: com.example.notetakingapp.data.local.NoteDao,
    private val categoryDao: com.example.notetakingapp.data.local.CategoryDao,
    private val tagDao: com.example.notetakingapp.data.local.TagDao
) {

    companion object {
        @Volatile
        private var INSTANCE: SmartFolderHelper? = null

        fun getInstance(
            context: Context,
            smartFolderDao: com.example.notetakingapp.data.local.SmartFolderDao,
            noteDao: com.example.notetakingapp.data.local.NoteDao,
            categoryDao: com.example.notetakingapp.data.local.CategoryDao,
            tagDao: com.example.notetakingapp.data.local.TagDao
        ): SmartFolderHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SmartFolderHelper(context, smartFolderDao, noteDao, categoryDao, tagDao).also { INSTANCE = it }
            }
        }
    }

    /**
     * Get notes that match a smart folder's filter rules
     */
    suspend fun getNotesForSmartFolder(folder: SmartFolder): List<Note> = withContext(Dispatchers.IO) {
        try {
            val allNotes = noteDao.getAllNotesSync()
            val categories = categoryDao.getAllCategoriesSync()
            val tags = tagDao.getAllTagsSync()

            allNotes.filter { note ->
                folder.matchesNote(note, categories, tags)
            }.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting notes for smart folder ${folder.name}", e)
            emptyList()
        }
    }

    /**
     * Update note counts for all smart folders
     */
    suspend fun updateAllFolderStats() = withContext(Dispatchers.IO) {
        try {
            val folders = smartFolderDao.getAllSmartFoldersSync()
            val categories = categoryDao.getAllCategoriesSync()
            val tags = tagDao.getAllTagsSync()
            val allNotes = noteDao.getAllNotesSync()

            for (folder in folders) {
                val matchingNotes = allNotes.filter { note ->
                    folder.matchesNote(note, categories, tags)
                }.size

                smartFolderDao.updateFolderStats(folder.id, matchingNotes)
            }

            Log.d(TAG, "Updated stats for ${folders.size} smart folders")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating folder stats", e)
        }
    }

    /**
     * Initialize default system smart folders
     */
    suspend fun initializeSystemFolders() = withContext(Dispatchers.IO) {
        try {
            val existingCount = smartFolderDao.getSmartFolderCount()
            if (existingCount == 0) {
                val systemFolders = listOf(
                    SmartFolderTemplates.recentNotes(),
                    SmartFolderTemplates.importantNotes(),
                    SmartFolderTemplates.withAttachments(),
                    SmartFolderTemplates.longNotes()
                )
                smartFolderDao.insertSmartFolders(systemFolders)
                Log.d(TAG, "Initialized ${systemFolders.size} system smart folders")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing system folders", e)
        }
    }

    /**
     * Create a new smart folder
     */
    suspend fun createSmartFolder(
        name: String,
        description: String?,
        filterRules: FilterRules,
        icon: String?,
        color: String
    ): Long = withContext(Dispatchers.IO) {
        val folder = SmartFolder.create(
            name = name,
            description = description,
            filterRules = filterRules,
            icon = icon,
            color = color
        )
        smartFolderDao.insertSmartFolder(folder)
    }

    /**
     * Delete a smart folder (only user folders)
     */
    suspend fun deleteSmartFolder(folder: SmartFolder): Boolean = withContext(Dispatchers.IO) {
        if (folder.isSystem) {
            Log.w(TAG, "Cannot delete system smart folder: ${folder.name}")
            return@withContext false
        }
        smartFolderDao.deleteSmartFolder(folder)
        true
    }

    /**
     * Get available icons for smart folders
     */
    fun getAvailableIcons(): List<String> {
        return listOf(
            "folder", "star", "access_time", "attachment", "description",
            "edit", "bookmark", "label", "lightbulb", "favorite",
            "work", "home", "school", "shopping_cart", "flight",
            "restaurant", "local_cafe", "fitness_center", "music_note",
            "camera_alt", "palette", "code", "bug_report", "settings"
        )
    }

    /**
     * Get available colors for smart folders
     */
    fun getAvailableColors(): List<String> {
        return listOf(
            "#F44336", "#E91E63", "#9C27B0", "#673AB7",
            "#3F51B5", "#2196F3", "#03A9F4", "#00BCD4",
            "#009688", "#4CAF50", "#8BC34A", "#CDDC39",
            "#FFEB3B", "#FFC107", "#FF9800", "#FF5722"
        )
    }

    /**
     * Validate filter rules
     */
    fun validateFilterRules(rules: FilterRules): ValidationResult {
        val errors = mutableListOf<String>()

        // Check if at least one filter is set
        val hasAnyFilter = rules.categoryId != null ||
                !rules.tagIds.isNullOrEmpty() ||
                rules.dateRange != null ||
                !rules.containsText.isNullOrBlank() ||
                rules.isPinned != null ||
                rules.isArchived != null ||
                rules.hasAttachments != null ||
                rules.hasReminder != null ||
                !rules.noteType.isNullOrBlank() ||
                rules.minWordCount != null ||
                rules.maxWordCount != null ||
                !rules.color.isNullOrBlank()

        if (!hasAnyFilter) {
            errors.add("At least one filter criterion must be set")
        }

        // Check word count range
        if (rules.minWordCount != null && rules.maxWordCount != null) {
            if (rules.minWordCount > rules.maxWordCount) {
                errors.add("Minimum word count cannot be greater than maximum")
            }
        }

        // Check date range
        if (rules.dateRange?.type == DateRangeFilter.DateRangeType.CUSTOM) {
            if (rules.dateRange.customStartDate == null && rules.dateRange.customEndDate == null) {
                errors.add("Custom date range requires at least start or end date")
            }
        }

        return if (errors.isEmpty()) {
            ValidationResult(true, null)
        } else {
            ValidationResult(false, errors.joinToString("\n"))
        }
    }

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String?
    )
}
