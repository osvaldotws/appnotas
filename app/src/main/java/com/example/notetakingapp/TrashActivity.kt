package com.example.notetakingapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.databinding.ActivityTrashBinding
import com.example.notetakingapp.ui.adapter.NoteAdapter
import com.example.notetakingapp.ui.viewmodel.MainViewModel
import com.example.notetakingapp.util.PreferencesManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Trash Activity - Displays deleted notes that can be restored or permanently deleted
 * Notes stay in trash for 30 days before automatic permanent deletion
 */
class TrashActivity : BaseActivity() {

    private lateinit var binding: ActivityTrashBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var noteAdapter: NoteAdapter
    private var isRecreating = false // Flag to prevent infinite recreation loops

    companion object {
        private const val TRASH_RETENTION_DAYS = 30
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = getString(R.string.trash)
        }

        setupRecyclerView()
        observeTrashData()
        setupToolbarActions()

        // Clean up old trash items (older than retention period)
        cleanOldTrash()
    }

    override fun onResume() {
        super.onResume()
        // Reset the recreation flag after activity resumes
        isRecreating = false
    }
    
    override fun recreate() {
        if (!isRecreating) {
            isRecreating = true
            super.recreate()
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onItemClick = { note ->
                showTrashNoteOptions(note)
            },
            onLongClick = { note ->
                showTrashNoteOptions(note)
                true
            }
        )

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@TrashActivity)
            adapter = noteAdapter
        }
    }

    private fun observeTrashData() {
        viewModel.getDeletedNotes().observe(this) { deletedNotes ->
            if (deletedNotes.isEmpty()) {
                binding.emptyStateLayout.visibility = android.view.View.VISIBLE
                binding.recyclerView.visibility = android.view.View.GONE
            } else {
                binding.emptyStateLayout.visibility = android.view.View.GONE
                binding.recyclerView.visibility = android.view.View.VISIBLE
                noteAdapter.submitList(deletedNotes)

                // Update trash count info
                binding.trashInfoText.text = getString(R.string.trash_info, deletedNotes.size, TRASH_RETENTION_DAYS)
            }
        }
    }

    private fun setupToolbarActions() {
        binding.fabEmptyTrash.setOnClickListener {
            if (noteAdapter.currentList.isNotEmpty()) {
                confirmEmptyTrash()
            }
        }
    }

    private fun showTrashNoteOptions(note: Note) {
        val options = arrayOf(
            getString(R.string.restore_note),
            getString(R.string.permanently_delete),
            getString(R.string.cancel)
        )

        AlertDialog.Builder(this)
            .setTitle(note.title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> restoreNote(note)
                    1 -> confirmPermanentDelete(note)
                }
            }
            .show()
    }

    private fun restoreNote(note: Note) {
        lifecycleScope.launch {
            viewModel.restoreFromTrash(note.id)
            Toast.makeText(this@TrashActivity, getString(R.string.note_restored, note.title), Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmPermanentDelete(note: Note) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.permanently_delete))
            .setMessage(getString(R.string.permanent_delete_warning, note.title))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                permanentlyDeleteNote(note)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun permanentlyDeleteNote(note: Note) {
        lifecycleScope.launch {
            viewModel.permanentlyDeleteFromTrash(note.id)
            Toast.makeText(this@TrashActivity, getString(R.string.note_permanently_deleted, note.title), Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmEmptyTrash() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.empty_trash))
            .setMessage(getString(R.string.empty_trash_confirmation))
            .setPositiveButton(getString(R.string.empty)) { _, _ ->
                emptyTrash()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun emptyTrash() {
        lifecycleScope.launch {
            val deletedNotes = noteAdapter.currentList
            for (note in deletedNotes) {
                viewModel.permanentlyDeleteFromTrash(note.id)
            }
            Toast.makeText(this@TrashActivity, getString(R.string.trash_emptied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun cleanOldTrash() {
        lifecycleScope.launch {
            val threshold = System.currentTimeMillis() - (TRASH_RETENTION_DAYS * 24 * 60 * 60 * 1000L)
            viewModel.cleanOldTrash(threshold)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.trash_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_empty_trash -> {
                if (noteAdapter.currentList.isNotEmpty()) {
                    confirmEmptyTrash()
                } else {
                    Toast.makeText(this, getString(R.string.trash_already_empty), Toast.LENGTH_SHORT).show()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
