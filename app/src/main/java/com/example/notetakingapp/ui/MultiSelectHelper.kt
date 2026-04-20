package com.example.notetakingapp.ui

import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.R
import com.example.notetakingapp.data.model.Note

/**
 * Helper class for managing multi-selection mode in RecyclerView
 */
class MultiSelectHelper(
    private val recyclerView: RecyclerView,
    private val onSelectionChanged: (Int) -> Unit,
    private val onDeleteSelected: () -> Unit,
    private val onArchiveSelected: () -> Unit,
    private val onPinSelected: () -> Unit,
    private val onMoveSelected: () -> Unit,
    private val getAllNoteIds: () -> List<Long> = { emptyList() } // Callback to get all note IDs
) {
    private val selectedNotes = mutableSetOf<Long>()
    private var actionMode: ActionMode? = null
    private var isMultiSelectMode = false

    /**
     * Start multi-select mode programmatically (without long press)
     * This enters selection mode without pre-selecting any notes
     */
    fun startMultiSelectMode(adapter: RecyclerView.Adapter<*>) {
        if (!isMultiSelectMode) {
            isMultiSelectMode = true
            selectedNotes.clear()
            
            // Start action mode
            val activity = getContextFromRecyclerView(recyclerView)
            actionMode = activity?.startActionMode(object : ActionMode.Callback {
                override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                    mode?.menuInflater?.inflate(R.menu.multi_select_menu, menu)
                    return true
                }

                override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                    return false
                }

                override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                    return when (item?.itemId) {
                        R.id.action_delete_selected -> {
                            onDeleteSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_archive_selected -> {
                            onArchiveSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_pin_selected -> {
                            onPinSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_move_selected -> {
                            onMoveSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_select_all -> {
                            selectAll(adapter)
                            true
                        }
                        else -> false
                    }
                }

                override fun onDestroyActionMode(mode: ActionMode?) {
                    isMultiSelectMode = false
                    selectedNotes.clear()
                    actionMode = null
                    onSelectionChanged(0)
                    
                    // Notify adapter to refresh all items (remove checkboxes)
                    adapter.notifyDataSetChanged()
                }
            })
            
            // Update title to show 0 selected
            updateActionModeTitle()
            onSelectionChanged(0)
        }
    }

    /**
     * Start multi-select mode
     */
    fun startMultiSelect(noteId: Long, adapter: RecyclerView.Adapter<*>) {
        if (!isMultiSelectMode) {
            isMultiSelectMode = true
            selectedNotes.clear()
            
            // Start action mode
            val activity = getContextFromRecyclerView(recyclerView)
            actionMode = activity?.startActionMode(object : ActionMode.Callback {
                override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                    mode?.menuInflater?.inflate(R.menu.multi_select_menu, menu)
                    return true
                }

                override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                    return false
                }

                override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                    return when (item?.itemId) {
                        R.id.action_delete_selected -> {
                            onDeleteSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_archive_selected -> {
                            onArchiveSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_pin_selected -> {
                            onPinSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_move_selected -> {
                            onMoveSelected()
                            mode?.finish()
                            true
                        }
                        R.id.action_select_all -> {
                            selectAll(adapter)
                            true
                        }
                        else -> false
                    }
                }

                override fun onDestroyActionMode(mode: ActionMode?) {
                    isMultiSelectMode = false
                    selectedNotes.clear()
                    actionMode = null
                    onSelectionChanged(0)
                    
                    // Notify adapter to refresh all items (remove checkboxes)
                    adapter.notifyDataSetChanged()
                }
            })
            
            // Select the first note
            toggleSelection(noteId)
        }
    }

    /**
     * Toggle selection of a note
     */
    fun toggleSelection(noteId: Long): Boolean {
        if (selectedNotes.contains(noteId)) {
            selectedNotes.remove(noteId)
        } else {
            selectedNotes.add(noteId)
        }
        
        updateActionModeTitle()
        onSelectionChanged(selectedNotes.size)
        return selectedNotes.contains(noteId)
    }

    /**
     * Check if a note is selected
     */
    fun isSelected(noteId: Long): Boolean {
        return selectedNotes.contains(noteId)
    }

    /**
     * Get count of selected notes
     */
    fun getSelectedCount(): Int = selectedNotes.size

    /**
     * Get list of selected note IDs
     */
    fun getSelectedIds(): Set<Long> = selectedNotes.toSet()

    /**
     * Clear all selections
     */
    fun clearSelection() {
        selectedNotes.clear()
        actionMode?.finish()
    }

    /**
     * Select all items in the adapter
     */
    fun selectAll(adapter: RecyclerView.Adapter<*>) {
        // Get all note IDs using the callback
        val allNoteIds = getAllNoteIds()
        selectedNotes.clear()
        selectedNotes.addAll(allNoteIds)
        
        updateActionModeTitle()
        onSelectionChanged(selectedNotes.size)
        
        // Notify adapter to refresh and show checkboxes for all items
        adapter.notifyDataSetChanged()
    }

    /**
     * Check if in multi-select mode
     */
    fun isInMultiSelectMode(): Boolean = isMultiSelectMode

    /**
     * Update action mode title with selection count
     */
    private fun updateActionModeTitle() {
        actionMode?.title = recyclerView.context.getString(R.string.selected_count, selectedNotes.size)
    }

    /**
     * Get context from RecyclerView
     */
    private fun getContextFromRecyclerView(recyclerView: RecyclerView): android.app.Activity? {
        var context = recyclerView.context
        while (context is android.content.ContextWrapper) {
            if (context is android.app.Activity) {
                return context
            }
            context = context.baseContext
        }
        return null
    }
}
