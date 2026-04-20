package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.NoteWithTags

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isArchived = 0 AND deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL")
    suspend fun getAllNotesSync(): List<Note>

    @Query("SELECT * FROM notes WHERE categoryId = :categoryId AND isArchived = 0 AND deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByCategory(categoryId: Long): LiveData<List<Note>>

    // Note: For large datasets, consider migrating to FTS (Full Text Search) for better performance
    // Current LIKE queries cannot use indexes efficiently
    @Query("SELECT * FROM notes WHERE isArchived = 0 AND deletedAt IS NULL AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%') ORDER BY isPinned DESC, updatedAt DESC")
    fun searchNotes(query: String): LiveData<List<Note>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId AND deletedAt IS NULL")
    fun getNoteWithTags(noteId: Long): LiveData<NoteWithTags>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("SELECT * FROM notes WHERE id = :noteId AND deletedAt IS NULL")
    suspend fun getNoteById(noteId: Long): Note?

    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteByIdSync(noteId: Long): Note?

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :noteId")
    suspend fun updatePinStatus(noteId: Long, isPinned: Boolean)

    // New queries for enhanced features
    
    @Query("SELECT * FROM notes WHERE isArchived = 1 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getArchivedNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isPinned = 1 AND isArchived = 0 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getPinnedNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isDraft = 1 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getDrafts(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isPrivate = 1 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getPrivateNotes(): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE reminderDate IS NOT NULL AND reminderDate > :currentTime AND deletedAt IS NULL ORDER BY reminderDate ASC")
    fun getNotesWithReminders(currentTime: Long = System.currentTimeMillis()): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND parentNoteId = :parentNoteId AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getChildNotes(parentNoteId: Long): LiveData<List<Note>>

    @Query("UPDATE notes SET isArchived = :isArchived WHERE id = :noteId")
    suspend fun updateArchiveStatus(noteId: Long, isArchived: Boolean)

    @Query("UPDATE notes SET isEncrypted = :isEncrypted WHERE id = :noteId")
    suspend fun updateEncryptionStatus(noteId: Long, isEncrypted: Boolean)

    @Query("UPDATE notes SET reminderDate = :reminderDate WHERE id = :noteId")
    suspend fun updateReminderDate(noteId: Long, reminderDate: Long?)

    @Query("UPDATE notes SET isPrivate = :isPrivate WHERE id = :noteId")
    suspend fun updatePrivateStatus(noteId: Long, isPrivate: Boolean)

    @Query("UPDATE notes SET wordCount = :wordCount, characterCount = :charCount, estimatedReadTime = :readTime WHERE id = :noteId")
    suspend fun updateNoteStats(noteId: Long, wordCount: Int, charCount: Int, readTime: Int)

    @Query("SELECT COUNT(*) FROM notes WHERE isArchived = 0 AND deletedAt IS NULL")
    suspend fun getActiveNotesCount(): Int

    @Query("SELECT COUNT(*) FROM notes WHERE isArchived = 1 AND deletedAt IS NULL")
    suspend fun getArchivedNotesCount(): Int

    @Query("SELECT COUNT(*) FROM notes WHERE isDraft = 1 AND deletedAt IS NULL")
    suspend fun getDraftsCount(): Int

    @Query("SELECT SUM(wordCount) FROM notes WHERE isArchived = 0 AND deletedAt IS NULL")
    suspend fun getTotalWordCount(): Int?

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' AND deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC LIMIT :limit")
    suspend fun searchNotesSync(query: String, limit: Int = 100): List<Note>

    @Query("SELECT * FROM notes WHERE categoryId IN (:categoryIds) AND isArchived = 0 AND deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesByCategories(categoryIds: List<Long>): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE createdAt BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY createdAt DESC")
    fun getNotesByDateRange(startDate: Long, endDate: Long): LiveData<List<Note>>

    @Query("SELECT DISTINCT categoryId FROM notes WHERE categoryId IS NOT NULL AND isArchived = 0 AND deletedAt IS NULL")
    suspend fun getUsedCategoryIds(): List<Long?>

    @Query("UPDATE notes SET version = version + 1 WHERE id = :noteId")
    suspend fun incrementVersion(noteId: Long)

    @Query("SELECT * FROM notes WHERE lastBackupDate IS NULL OR lastBackupDate < :threshold AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getNotesNeedingBackup(threshold: Long): LiveData<List<Note>>

    @Query("DELETE FROM notes WHERE isArchived = 1 AND updatedAt < :threshold AND deletedAt IS NULL")
    suspend fun deleteOldArchivedNotes(threshold: Long)

    @Query("SELECT * FROM notes WHERE isEncrypted = 1 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getEncryptedNotes(): LiveData<List<Note>>

    @Query("UPDATE notes SET linkedNoteIds = :linkedNoteIds WHERE id = :noteId")
    suspend fun updateLinkedNotes(noteId: Long, linkedNoteIds: String?)

    @Query("SELECT * FROM notes WHERE noteType = :type AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getNotesByType(type: String): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY CASE WHEN :sortBy = 'title' THEN title WHEN :sortBy = 'created' THEN CAST(createdAt AS TEXT) ELSE CAST(updatedAt AS TEXT) END COLLATE NOCASE ASC")
    fun getNotesSorted(sortBy: String = "updated"): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND deletedAt IS NULL ORDER BY isPinned DESC, CASE WHEN :orderBy = 'title' THEN title COLLATE NOCASE WHEN :orderBy = 'created' THEN CAST(createdAt AS TEXT) WHEN :orderBy = 'category' THEN CAST(categoryId AS TEXT) ELSE CAST(updatedAt AS TEXT) END ASC")
    fun getNotesOrdered(orderBy: String = "updated"): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE reminderDate BETWEEN :startTime AND :endTime AND deletedAt IS NULL ORDER BY reminderDate ASC")
    fun getNotesWithRemindersInRange(startTime: Long, endTime: Long): LiveData<List<Note>>

    @Query("SELECT * FROM notes WHERE recurrenceRule IS NOT NULL AND isArchived = 0 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getRecurringNotes(): LiveData<List<Note>>

    @Query("UPDATE notes SET attachments = :attachments WHERE id = :noteId")
    suspend fun updateAttachments(noteId: Long, attachments: String?)

    @Query("SELECT attachments FROM notes WHERE id = :noteId")
    suspend fun getAttachmentsForNote(noteId: Long): String?

    @Query("SELECT * FROM notes WHERE location IS NOT NULL AND isArchived = 0 AND deletedAt IS NULL ORDER BY updatedAt DESC")
    fun getNotesWithLocation(): LiveData<List<Note>>

    @Query("DELETE FROM notes WHERE isDraft = 1 AND updatedAt < :threshold AND deletedAt IS NULL")
    suspend fun deleteOldDrafts(threshold: Long)

    // Recycle Bin / Trash methods
    @Query("SELECT * FROM notes WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getDeletedNotes(): LiveData<List<Note>>

    @Query("UPDATE notes SET deletedAt = :deletedAt WHERE id = :noteId")
    suspend fun moveToTrash(noteId: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :noteId")
    suspend fun restoreFromTrash(noteId: Long)

    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL AND deletedAt < :threshold")
    suspend fun permanentlyDeleteOldTrash(threshold: Long)

    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL AND id = :noteId")
    suspend fun permanentlyDeleteFromTrash(noteId: Long)

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NOT NULL")
    suspend fun getTrashCount(): Int

    @Query("UPDATE notes SET deletedAt = :deletedAt WHERE id IN (:noteIds)")
    suspend fun moveMultipleToTrash(noteIds: List<Long>, deletedAt: Long = System.currentTimeMillis())
}
