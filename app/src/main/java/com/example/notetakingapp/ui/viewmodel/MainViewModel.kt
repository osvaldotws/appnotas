package com.example.notetakingapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.notetakingapp.data.local.AppDatabase
import com.example.notetakingapp.data.model.Attachment
import com.example.notetakingapp.data.model.Category
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.data.model.Tag
import com.example.notetakingapp.data.repository.CategoryRepository
import com.example.notetakingapp.data.repository.NoteRepository
import com.example.notetakingapp.data.repository.TagRepository
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val noteDao = database.noteDao()
    private val noteRepository = NoteRepository(noteDao)
    private val categoryRepository = CategoryRepository(database.categoryDao())
    private val tagRepository = TagRepository(database.tagDao())

    val allNotes: LiveData<List<Note>> = noteRepository.allNotes
    val allCategories: LiveData<List<Category>> = categoryRepository.allCategories
    val allTags: LiveData<List<Tag>> = tagRepository.allTags

    private val _currentCategoryFilter = MutableLiveData<Long?>()
    val currentCategoryFilter: LiveData<Long?> = _currentCategoryFilter

    private val _searchQuery = MutableLiveData<String>()
    val searchQuery: LiveData<String> = _searchQuery

    // Filter modes for different views
    enum class FilterMode {
        ALL_NOTES,
        ARCHIVED,
        DRAFTS,
        FAVORITES,
        CALENDAR,
        TRASH
    }

    private val _currentFilterMode = MutableLiveData<FilterMode>()
    val currentFilterMode: LiveData<FilterMode> = _currentFilterMode

    // Sort order options: "updated", "title", "created", "category"
    private val _currentSortOrder = MutableLiveData<String>("updated")
    val currentSortOrder: LiveData<String> = _currentSortOrder

    fun getFilteredNotes(): LiveData<List<Note>> {
        return when (_currentFilterMode.value) {
            FilterMode.ARCHIVED -> noteDao.getArchivedNotes()
            FilterMode.DRAFTS -> noteDao.getDrafts()
            FilterMode.FAVORITES -> noteDao.getPinnedNotes()
            FilterMode.TRASH -> noteDao.getDeletedNotes()
            else -> {
                when {
                    _searchQuery.value?.isNotBlank() == true -> {
                        noteRepository.searchNotes(_searchQuery.value!!)
                    }
                    _currentCategoryFilter.value != null -> {
                        noteRepository.getNotesByCategory(_currentCategoryFilter.value!!)
                    }
                    else -> {
                        // Apply sorting to all notes
                        val sortOrder = _currentSortOrder.value ?: "updated"
                        noteDao.getNotesOrdered(sortOrder)
                    }
                }
            }
        }
    }

    /**
     * Get deleted notes (trash)
     */
    fun getDeletedNotes(): LiveData<List<Note>> {
        return noteDao.getDeletedNotes()
    }

    /**
     * Move note to trash
     */
    fun moveToTrash(noteId: Long) {
        viewModelScope.launch {
            noteDao.moveToTrash(noteId)
        }
    }

    /**
     * Restore note from trash
     */
    fun restoreFromTrash(noteId: Long) {
        viewModelScope.launch {
            noteDao.restoreFromTrash(noteId)
        }
    }

    /**
     * Permanently delete note from trash
     */
    fun permanentlyDeleteFromTrash(noteId: Long) {
        viewModelScope.launch {
            noteDao.permanentlyDeleteFromTrash(noteId)
        }
    }

    /**
     * Clean old trash items (older than threshold)
     */
    suspend fun cleanOldTrash(threshold: Long) {
        noteDao.permanentlyDeleteOldTrash(threshold)
    }

    fun setSortOrder(sortOrder: String) {
        _currentSortOrder.value = sortOrder
    }

    fun setFilterMode(mode: FilterMode) {
        _currentFilterMode.value = mode
    }

    /**
     * Gets a note by ID with proper null handling
     */
    suspend fun getNoteByIdSafe(noteId: Long): Note? {
        return try {
            noteRepository.getNoteById(noteId)
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "Error getting note by ID", e)
            null
        }
    }

    fun setCategoryFilter(categoryId: Long?) {
        _currentCategoryFilter.value = categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun insertNote(note: Note, callback: (Long) -> Unit) {
        viewModelScope.launch {
            val id = noteRepository.insertNote(note)
            callback(id)
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            noteRepository.updateNote(note)
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteRepository.deleteNote(note)
        }
    }

    fun updatePinStatus(noteId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            noteRepository.updatePinStatus(noteId, isPinned)
        }
    }

    fun insertCategory(category: Category, callback: (Long) -> Unit) {
        viewModelScope.launch {
            val id = categoryRepository.insertCategory(category)
            callback(id)
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            categoryRepository.updateCategory(category)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            categoryRepository.deleteCategory(category)
        }
    }

    fun insertTag(tag: Tag, callback: (Long) -> Unit) {
        viewModelScope.launch {
            val id = tagRepository.insertTag(tag)
            callback(id)
        }
    }

    fun updateTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.updateTag(tag)
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            tagRepository.deleteTag(tag)
        }
    }

    suspend fun getNoteById(noteId: Long): Note? {
        return noteRepository.getNoteById(noteId)
    }

    suspend fun getCategoryById(categoryId: Long): Category? {
        return categoryRepository.getCategoryById(categoryId)
    }

    suspend fun getTagById(tagId: Long): Tag? {
        return tagRepository.getTagById(tagId)
    }

    suspend fun addTagToNote(noteId: Long, tagId: Long) {
        tagRepository.addTagToNote(noteId, tagId)
    }

    suspend fun removeTagFromNote(noteId: Long, tagId: Long) {
        tagRepository.removeTagFromNote(noteId, tagId)
    }

    suspend fun setTagsForNote(noteId: Long, tagIds: List<Long>) {
        tagRepository.setTagsForNote(noteId, tagIds)
    }

    suspend fun getTagIdsForNote(noteId: Long): List<Long> {
        return tagRepository.getTagIdsForNote(noteId)
    }
    
    suspend fun getAttachmentsForNote(noteId: Long): List<Attachment> {
        return database.attachmentDao().getAttachmentsForNoteSync(noteId)
    }
    
    fun insertAttachment(attachment: Attachment) {
        viewModelScope.launch {
            database.attachmentDao().insertAttachment(attachment)
        }
    }
    
    fun deleteAttachment(attachment: Attachment) {
        viewModelScope.launch {
            database.attachmentDao().deleteAttachment(attachment)
        }
    }

    suspend fun clearAllSearchHistory() {
        database.searchHistoryDao().clearAllSearches()
    }
}
