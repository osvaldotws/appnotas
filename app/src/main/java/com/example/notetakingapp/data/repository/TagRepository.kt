package com.example.notetakingapp.data.repository

import androidx.lifecycle.LiveData
import com.example.notetakingapp.data.local.TagDao
import com.example.notetakingapp.data.model.NoteTagCrossRef
import com.example.notetakingapp.data.model.Tag

class TagRepository(private val tagDao: TagDao) {

    val allTags: LiveData<List<Tag>> = tagDao.getAllTags()

    suspend fun insertTag(tag: Tag): Long {
        return tagDao.insertTag(tag)
    }

    suspend fun updateTag(tag: Tag) {
        tagDao.updateTag(tag)
    }

    suspend fun deleteTag(tag: Tag) {
        tagDao.deleteTag(tag)
    }

    suspend fun deleteTagById(tagId: Long) {
        tagDao.deleteTagById(tagId)
    }

    suspend fun getTagById(tagId: Long): Tag? {
        return tagDao.getTagById(tagId)
    }

    suspend fun addTagToNote(noteId: Long, tagId: Long) {
        tagDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId, tagId))
    }

    suspend fun removeTagFromNote(noteId: Long, tagId: Long) {
        tagDao.deleteNoteTagCrossRef(NoteTagCrossRef(noteId, tagId))
    }

    suspend fun setTagsForNote(noteId: Long, tagIds: List<Long>) {
        tagDao.deleteTagsForNote(noteId)
        tagIds.forEach { tagId ->
            tagDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId, tagId))
        }
    }

    suspend fun getTagIdsForNote(noteId: Long): List<Long> {
        return tagDao.getTagIdsForNote(noteId)
    }
}
