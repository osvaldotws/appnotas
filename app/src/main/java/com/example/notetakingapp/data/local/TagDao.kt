package com.example.notetakingapp.data.local

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.notetakingapp.data.model.Tag
import com.example.notetakingapp.data.model.NoteTagCrossRef

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY isFavorite DESC, usageCount DESC, name ASC")
    fun getAllTags(): LiveData<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY isFavorite DESC, usageCount DESC, name ASC")
    suspend fun getAllTagsSync(): List<Tag>

    @Query("SELECT * FROM tags WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteTags(): LiveData<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY usageCount DESC LIMIT :limit")
    suspend fun getMostUsedTags(limit: Int = 10): List<Tag>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: Tag): Long

    @Update
    suspend fun updateTag(tag: Tag)

    @Delete
    suspend fun deleteTag(tag: Tag)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTagById(tagId: Long)

    @Query("SELECT * FROM tags WHERE id = :tagId")
    suspend fun getTagById(tagId: Long): Tag?

    @Query("SELECT COUNT(*) FROM tags WHERE LOWER(name) = LOWER(:name)")
    suspend fun countTagsByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef)

    @Delete
    suspend fun deleteNoteTagCrossRef(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun deleteTagsForNote(noteId: Long)

    @Query("SELECT tagId FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun getTagIdsForNote(noteId: Long): List<Long>

    @Query("UPDATE tags SET usageCount = usageCount + 1 WHERE id IN (:tagIds)")
    suspend fun incrementTagUsageCount(tagIds: List<Long>)

    @Query("UPDATE tags SET usageCount = MAX(0, usageCount - 1) WHERE id = :tagId")
    suspend fun decrementTagUsageCount(tagId: Long)
}
