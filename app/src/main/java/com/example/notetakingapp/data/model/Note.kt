package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["isArchived"]),
        Index(value = ["isPinned"]),
        Index(value = ["categoryId"]),
        Index(value = ["reminderDate"]),
        Index(value = ["updatedAt"]),
        Index(value = ["createdAt"]),
        Index(value = ["deletedAt"])
    ]
)
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val color: String = "#FFFFFF",
    // New fields for enhanced features
    val isArchived: Boolean = false,
    val isEncrypted: Boolean = false,
    val reminderDate: Long? = null,
    val attachments: String? = null, // JSON array of attachment paths/URIs
    val noteType: String = "text", // text, checklist, voice, image
    val isDraft: Boolean = false,
    val parentNoteId: Long? = null, // For wiki-style links
    val linkedNoteIds: String? = null, // JSON array of linked note IDs
    val version: Int = 1,
    val tags: String? = null, // Cached tag names for quick display
    val wordCount: Int = 0,
    val characterCount: Int = 0,
    val estimatedReadTime: Int = 0, // in seconds
    val location: String? = null, // GPS coordinates for location-based reminders
    val isPrivate: Boolean = false, // Hidden behind additional authentication
    val recurrenceRule: String? = null, // iCalendar RRULE for recurring notes
    val lastBackupDate: Long? = null,
    val deletedAt: Long? = null // Null if not in trash, timestamp when moved to trash
)
