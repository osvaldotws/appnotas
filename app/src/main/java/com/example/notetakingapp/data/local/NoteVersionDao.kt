package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.NoteVersion

@Dao
interface NoteVersionDao {
    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY versionNumber DESC")
    fun getVersionsForNote(noteId: Long): LiveData<List<NoteVersion>>

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY versionNumber DESC LIMIT :limit")
    suspend fun getRecentVersionsSync(noteId: Long, limit: Int = 10): List<NoteVersion>

    @Query("SELECT * FROM note_versions WHERE id = :versionId")
    suspend fun getVersionById(versionId: Long): NoteVersion?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersion(version: NoteVersion): Long

    @Delete
    suspend fun deleteVersion(version: NoteVersion)

    @Query("DELETE FROM note_versions WHERE noteId = :noteId AND versionNumber < :minVersion")
    suspend fun deleteOldVersions(noteId: Long, minVersion: Int)

    @Query("SELECT MAX(versionNumber) FROM note_versions WHERE noteId = :noteId")
    suspend fun getMaxVersionNumber(noteId: Long): Int?

    @Query("SELECT COUNT(*) FROM note_versions WHERE noteId = :noteId")
    suspend fun getVersionCount(noteId: Long): Int

    @Query("DELETE FROM note_versions WHERE noteId = :noteId")
    suspend fun deleteAllVersionsForNote(noteId: Long)
}
