package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attachments")
data class Attachment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    val uri: String,
    val type: String, // image, audio, video, file
    val fileName: String,
    val fileSize: Long = 0,
    val mimeType: String? = null,
    val thumbnailUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val metadata: String? = null // JSON with additional info (duration for audio, dimensions for images, etc.)
)
