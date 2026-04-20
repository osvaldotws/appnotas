package com.example.notetakingapp.data.repository

import androidx.lifecycle.LiveData
import com.example.notetakingapp.data.local.NoteDao
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.NoteWithTags

class NoteRepository(private val noteDao: NoteDao) {

    val allNotes: LiveData<List<Note>> = noteDao.getAllNotes()

    fun getNotesByCategory(categoryId: Long): LiveData<List<Note>> {
        return noteDao.getNotesByCategory(categoryId)
    }

    fun searchNotes(query: String): LiveData<List<Note>> {
        return noteDao.searchNotes(query)
    }

    fun getNoteWithTags(noteId: Long): LiveData<NoteWithTags> {
        return noteDao.getNoteWithTags(noteId)
    }

    suspend fun getNoteById(noteId: Long): Note? {
        return noteDao.getNoteById(noteId)
    }

    suspend fun insertNote(note: Note): Long {
        return noteDao.insertNote(note)
    }

    suspend fun updateNote(note: Note) {
        noteDao.updateNote(note)
    }

    suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note)
    }

    suspend fun deleteNoteById(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }

    suspend fun updatePinStatus(noteId: Long, isPinned: Boolean) {
        noteDao.updatePinStatus(noteId, isPinned)
    }
}
