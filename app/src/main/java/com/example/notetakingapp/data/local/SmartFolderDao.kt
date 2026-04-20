package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.SmartFolder

@Dao
interface SmartFolderDao {
    @Query("SELECT * FROM smart_folders ORDER BY sortOrder ASC, name ASC")
    fun getAllSmartFolders(): LiveData<List<SmartFolder>>

    @Query("SELECT * FROM smart_folders ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSmartFoldersSync(): List<SmartFolder>

    @Query("SELECT * FROM smart_folders WHERE id = :id")
    suspend fun getSmartFolderById(id: Long): SmartFolder?

    @Query("SELECT * FROM smart_folders WHERE isSystem = 0 ORDER BY name ASC")
    fun getUserSmartFolders(): LiveData<List<SmartFolder>>

    @Query("SELECT * FROM smart_folders WHERE isSystem = 1 ORDER BY sortOrder ASC")
    fun getSystemSmartFolders(): LiveData<List<SmartFolder>>

    @Query("SELECT COUNT(*) FROM smart_folders")
    suspend fun getSmartFolderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmartFolder(folder: SmartFolder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmartFolders(folders: List<SmartFolder>): List<Long>

    @Update
    suspend fun updateSmartFolder(folder: SmartFolder)

    @Update
    suspend fun updateSmartFolders(folders: List<SmartFolder>)

    @Delete
    suspend fun deleteSmartFolder(folder: SmartFolder)

    @Query("DELETE FROM smart_folders WHERE id = :id")
    suspend fun deleteSmartFolderById(id: Long)

    @Query("DELETE FROM smart_folders WHERE isSystem = 0")
    suspend fun deleteAllUserSmartFolders()

    @Query("UPDATE smart_folders SET noteCount = :count, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateFolderStats(id: Long, count: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE smart_folders SET sortOrder = :newOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, newOrder: Int)

    @Query("SELECT * FROM smart_folders WHERE name LIKE '%' || :searchQuery || '%' OR description LIKE '%' || :searchQuery || '%'")
    fun searchSmartFolders(searchQuery: String): LiveData<List<SmartFolder>>
}
