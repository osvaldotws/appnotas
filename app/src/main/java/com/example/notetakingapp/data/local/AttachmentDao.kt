package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.Attachment

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    fun getAttachmentsForNote(noteId: Long): LiveData<List<Attachment>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
    suspend fun getAttachmentsForNoteSync(noteId: Long): List<Attachment>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getAttachmentById(id: Long): Attachment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: Attachment): Long

    @Update
    suspend fun updateAttachment(attachment: Attachment)

    @Delete
    suspend fun deleteAttachment(attachment: Attachment)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteAttachmentById(id: Long)

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteAllAttachmentsForNote(noteId: Long)

    @Query("SELECT * FROM attachments WHERE type = :type ORDER BY createdAt DESC")
    fun getAttachmentsByType(type: String): LiveData<List<Attachment>>

    @Query("SELECT SUM(fileSize) FROM attachments WHERE noteId = :noteId")
    suspend fun getTotalAttachmentSizeForNote(noteId: Long): Long?
}
