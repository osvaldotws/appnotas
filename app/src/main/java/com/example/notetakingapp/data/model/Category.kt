package com.example.notetakingapp.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["name"], unique = true)
    ]
)
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val color: String = "#2196F3",
    val createdAt: Long = System.currentTimeMillis(),
    // New fields for hierarchical categories
    val parentId: Long? = null, // For nested categories
    val description: String? = null,
    val isFavorite: Boolean = false, // Mark frequently used categories as favorites
    val sortOrder: Int = 0 // Custom sort order
)
