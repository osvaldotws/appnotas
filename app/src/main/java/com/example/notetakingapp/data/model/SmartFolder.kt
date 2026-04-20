package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

/**
 * Enhanced Smart Folder model with dynamic filtering capabilities
 * Smart folders automatically collect notes based on filter rules
 */
@Entity(tableName = "smart_folders")
data class SmartFolder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val filterRules: String, // JSON object with filter criteria
    val icon: String? = null,
    val color: String = "#2196F3",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val isSystem: Boolean = false, // System folders can't be deleted
    val noteCount: Int = 0, // Cached count of matching notes
    val lastUpdated: Long = System.currentTimeMillis() // When folder was last refreshed
) {
    companion object {
        private val gson = Gson()

        /**
         * Create a smart folder from filter rules object
         */
        fun create(
            name: String,
            description: String? = null,
            filterRules: FilterRules,
            icon: String? = null,
            color: String = "#2196F3"
        ): SmartFolder {
            return SmartFolder(
                name = name,
                description = description,
                filterRules = gson.toJson(filterRules),
                icon = icon,
                color = color
            )
        }

        /**
         * Parse filter rules from JSON string
         */
        fun parseFilterRules(json: String): FilterRules {
            return try {
                gson.fromJson(json, FilterRules::class.java)
            } catch (e: Exception) {
                FilterRules()
            }
        }
    }

    /**
     * Get parsed filter rules
     */
    fun getParsedFilterRules(): FilterRules {
        return parseFilterRules(filterRules)
    }

    /**
     * Check if a note matches this folder's filter rules
     */
    fun matchesNote(note: Note, categories: List<Category> = emptyList(), tags: List<Tag> = emptyList()): Boolean {
        val rules = getParsedFilterRules()
        return rules.matchesNote(note, categories, tags)
    }
}

/**
 * Filter rules for smart folders
 */
data class FilterRules(
    @SerializedName("categoryId")
    val categoryId: Long? = null,

    @SerializedName("tagIds")
    val tagIds: List<Long>? = null,

    @SerializedName("dateRange")
    val dateRange: DateRangeFilter? = null,

    @SerializedName("containsText")
    val containsText: String? = null,

    @SerializedName("isPinned")
    val isPinned: Boolean? = null,

    @SerializedName("isArchived")
    val isArchived: Boolean? = null,

    @SerializedName("hasAttachments")
    val hasAttachments: Boolean? = null,

    @SerializedName("hasReminder")
    val hasReminder: Boolean? = null,

    @SerializedName("noteType")
    val noteType: String? = null,

    @SerializedName("minWordCount")
    val minWordCount: Int? = null,

    @SerializedName("maxWordCount")
    val maxWordCount: Int? = null,

    @SerializedName("color")
    val color: String? = null,

    @SerializedName("matchAllTags")
    val matchAllTags: Boolean = false, // If true, note must have ALL specified tags

    @SerializedName("excludeArchived")
    val excludeArchived: Boolean = true, // Default to excluding archived notes

    @SerializedName("excludePrivate")
    val excludePrivate: Boolean = false
) {
    constructor() : this(
        categoryId = null,
        tagIds = null,
        dateRange = null,
        containsText = null,
        isPinned = null,
        isArchived = null,
        hasAttachments = null,
        hasReminder = null,
        noteType = null,
        minWordCount = null,
        maxWordCount = null,
        color = null,
        matchAllTags = false,
        excludeArchived = true,
        excludePrivate = false
    )

    /**
     * Check if a note matches all filter rules
     */
    fun matchesNote(note: Note, categories: List<Category> = emptyList(), tags: List<Tag> = emptyList()): Boolean {
        // Check category
        if (categoryId != null && note.categoryId != categoryId) {
            return false
        }

        // Check tags
        if (!tagIds.isNullOrEmpty()) {
            val noteTagIds = parseNoteTags(note.tags)
            if (matchAllTags) {
                // Note must have ALL specified tags
                if (!tagIds.all { it in noteTagIds }) {
                    return false
                }
            } else {
                // Note must have AT LEAST ONE specified tag
                if (!tagIds.any { it in noteTagIds }) {
                    return false
                }
            }
        }

        // Check date range
        if (dateRange != null && !dateRange.matchesNote(note)) {
            return false
        }

        // Check text contains
        if (!containsText.isNullOrBlank()) {
            val searchText = containsText.lowercase()
            if (!note.title.lowercase().contains(searchText) &&
                !note.content.lowercase().contains(searchText)) {
                return false
            }
        }

        // Check pinned status
        if (isPinned != null && note.isPinned != isPinned) {
            return false
        }

        // Check archived status
        if (isArchived != null && note.isArchived != isArchived) {
            return false
        }

        // Check attachments
        if (hasAttachments != null) {
            val hasAttachments = !note.attachments.isNullOrBlank() && note.attachments != "[]"
            if (hasAttachments != this.hasAttachments) {
                return false
            }
        }

        // Check reminder
        if (hasReminder != null) {
            val hasReminder = note.reminderDate != null && note.reminderDate > 0
            if (hasReminder != this.hasReminder) {
                return false
            }
        }

        // Check note type
        if (!noteType.isNullOrBlank() && note.noteType != noteType) {
            return false
        }

        // Check word count range
        if (minWordCount != null && note.wordCount < minWordCount) {
            return false
        }
        if (maxWordCount != null && note.wordCount > maxWordCount) {
            return false
        }

        // Check color
        if (!color.isNullOrBlank() && note.color != color) {
            return false
        }

        // Check exclude archived
        if (excludeArchived && note.isArchived) {
            return false
        }

        // Check exclude private
        if (excludePrivate && note.isPrivate) {
            return false
        }

        return true
    }

    private fun parseNoteTags(tagsJson: String?): Set<Long> {
        if (tagsJson.isNullOrBlank()) return emptySet()
        return try {
            Gson().fromJson(tagsJson, Array<Long>::class.java).toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }
}

/**
 * Date range filter options
 */
data class DateRangeFilter(
    @SerializedName("type")
    val type: DateRangeType = DateRangeType.ALL,

    @SerializedName("customStartDate")
    val customStartDate: Long? = null,

    @SerializedName("customEndDate")
    val customEndDate: Long? = null,

    @SerializedName("daysAgo")
    val daysAgo: Int? = null
) {
    enum class DateRangeType {
        ALL, TODAY, THIS_WEEK, THIS_MONTH, LAST_30_DAYS, LAST_90_DAYS, THIS_YEAR, CUSTOM
    }

    fun matchesNote(note: Note): Boolean {
        val now = System.currentTimeMillis()

        when (type) {
            DateRangeType.ALL -> return true
            DateRangeType.TODAY -> {
                val todayStart = getDayStart(now)
                return note.createdAt >= todayStart
            }
            DateRangeType.THIS_WEEK -> {
                val weekStart = getWeekStart(now)
                return note.createdAt >= weekStart
            }
            DateRangeType.THIS_MONTH -> {
                val monthStart = getMonthStart(now)
                return note.createdAt >= monthStart
            }
            DateRangeType.LAST_30_DAYS -> {
                val thirtyDaysAgo = now - (30L * 24 * 60 * 60 * 1000)
                return note.createdAt >= thirtyDaysAgo
            }
            DateRangeType.LAST_90_DAYS -> {
                val ninetyDaysAgo = now - (90L * 24 * 60 * 60 * 1000)
                return note.createdAt >= ninetyDaysAgo
            }
            DateRangeType.THIS_YEAR -> {
                val yearStart = getYearStart(now)
                return note.createdAt >= yearStart
            }
            DateRangeType.CUSTOM -> {
                if (customStartDate != null && note.createdAt < customStartDate) {
                    return false
                }
                if (customEndDate != null && note.createdAt > customEndDate) {
                    return false
                }
                return true
            }
        }
    }

    private fun getDayStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getWeekStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getMonthStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getYearStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.DAY_OF_YEAR, 1)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}

// Predefined smart folder templates
object SmartFolderTemplates {
    fun recentNotes(): SmartFolder {
        return SmartFolder.create(
            name = "Recent Notes",
            description = "Notes created in the last 7 days",
            filterRules = FilterRules(
                dateRange = DateRangeFilter(type = DateRangeFilter.DateRangeType.LAST_30_DAYS),
                excludeArchived = true
            ),
            icon = "access_time",
            color = "#4CAF50"
        )
    }

    fun importantNotes(): SmartFolder {
        return SmartFolder.create(
            name = "Important",
            description = "Pinned notes with reminders",
            filterRules = FilterRules(
                isPinned = true,
                hasReminder = true,
                excludeArchived = true
            ),
            icon = "star",
            color = "#FF9800"
        )
    }

    fun withAttachments(): SmartFolder {
        return SmartFolder.create(
            name = "With Attachments",
            description = "Notes that contain images or files",
            filterRules = FilterRules(
                hasAttachments = true,
                excludeArchived = true
            ),
            icon = "attachment",
            color = "#2196F3"
        )
    }

    fun longNotes(): SmartFolder {
        return SmartFolder.create(
            name = "Long Notes",
            description = "Notes with more than 500 words",
            filterRules = FilterRules(
                minWordCount = 500,
                excludeArchived = true
            ),
            icon = "description",
            color = "#9C27B0"
        )
    }

    fun drafts(): SmartFolder {
        return SmartFolder.create(
            name = "Drafts",
            description = "Unfinished notes",
            filterRules = FilterRules(
                isArchived = false
            ),
            icon = "edit",
            color = "#607D8B"
        )
    }
}
