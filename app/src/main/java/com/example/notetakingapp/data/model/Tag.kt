package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["name"], unique = true)
    ]
)
data class Tag(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val color: String = "#4CAF50",
    // New fields for enhanced features
    val isFavorite: Boolean = false, // Mark frequently used tags as favorites
    val usageCount: Int = 0, // Track how often tag is used
    val createdAt: Long = System.currentTimeMillis()
)
