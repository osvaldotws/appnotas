package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "note_versions")
data class NoteVersion(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    val title: String,
    val content: String,
    val categoryId: Long? = null,
    val tags: String? = null, // JSON array of tag IDs
    val versionNumber: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val changeSummary: String? = null, // Description of what changed
    val isAutoSaved: Boolean = false // true if auto-saved, false if manual snapshot
)
