package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.SearchHistory

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSearches(limit: Int = 20): LiveData<List<SearchHistory>>

    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentSearchesSync(limit: Int = 20): List<SearchHistory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(history: SearchHistory): Long

    @Delete
    suspend fun deleteSearch(history: SearchHistory)

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun deleteSearchById(id: Long)

    @Query("DELETE FROM search_history")
    suspend fun clearAllSearches()

    @Query("DELETE FROM search_history WHERE timestamp < :threshold")
    suspend fun deleteOldSearches(threshold: Long)

    @Query("SELECT COUNT(*) FROM search_history")
    suspend fun getSearchHistoryCount(): Int
}
