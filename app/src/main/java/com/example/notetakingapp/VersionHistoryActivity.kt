package com.example.notetakingapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.data.local.AppDatabase
import com.example.notetakingapp.data.model.NoteVersion
import com.example.notetakingapp.databinding.ActivityVersionHistoryBinding
import com.example.notetakingapp.ui.VersionHistoryAdapter
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Activity to display and manage note version history
 */
class VersionHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVersionHistoryBinding
    private lateinit var database: AppDatabase
    private var noteId: Long = 0
    private val versionAdapter = VersionHistoryAdapter(
        onRestoreClick = { version ->
            showRestoreConfirmation(version)
        },
        onViewDetailsClick = { version ->
            showVersionDetails(version)
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVersionHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = AppDatabase.getDatabase(application)
        noteId = intent.getLongExtra("note_id", 0)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.version_history_title)

        setupRecyclerView()
        loadVersions()
    }

    private fun setupRecyclerView() {
        binding.versionsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@VersionHistoryActivity)
            adapter = versionAdapter
        }
    }

    private fun loadVersions() {
        lifecycleScope.launch {
            val versions = database.noteVersionDao().getRecentVersionsSync(noteId, limit = 100)

            if (versions.isEmpty()) {
                binding.emptyStateTextView.visibility = View.VISIBLE
                binding.versionsRecyclerView.visibility = View.GONE
            } else {
                binding.emptyStateTextView.visibility = View.GONE
                binding.versionsRecyclerView.visibility = View.VISIBLE
                versionAdapter.submitList(versions)
            }
        }
    }

    private fun showRestoreConfirmation(version: NoteVersion) {
        AlertDialog.Builder(this)
            .setTitle(R.string.restore_version)
            .setMessage("Restore this version? This will create a new version with the restored content.")
            .setPositiveButton(R.string.yes) { _, _ ->
                restoreVersion(version)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun restoreVersion(version: NoteVersion) {
        lifecycleScope.launch {
            // Get current note
            val currentNote = database.noteDao().getNoteByIdSync(noteId)
            currentNote?.let { note ->
                // Create a new version of current state before restoring
                val maxVersion = database.noteVersionDao().getMaxVersionNumber(noteId) ?: 0
                val newVersion = NoteVersion(
                    noteId = note.id,
                    title = note.title,
                    content = note.content,
                    categoryId = note.categoryId,
                    tags = note.tags,
                    versionNumber = maxVersion + 1,
                    createdAt = System.currentTimeMillis(),
                    changeSummary = "Restored from version ${version.versionNumber}",
                    isAutoSaved = false
                )
                database.noteVersionDao().insertVersion(newVersion)

                // Restore the selected version
                val updatedNote = note.copy(
                    title = version.title,
                    content = version.content,
                    categoryId = version.categoryId,
                    tags = version.tags,
                    updatedAt = System.currentTimeMillis(),
                    version = note.version + 1
                )
                database.noteDao().updateNote(updatedNote)

                Toast.makeText(this@VersionHistoryActivity, "Version restored successfully", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun showVersionDetails(version: NoteVersion) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_version_details, null)
        val titleText = dialogView.findViewById<TextView>(R.id.versionTitleText)
        val contentText = dialogView.findViewById<TextView>(R.id.versionContentText)
        val dateText = dialogView.findViewById<TextView>(R.id.versionDateText)
        val summaryText = dialogView.findViewById<TextView>(R.id.versionSummaryText)

        titleText.text = version.title
        contentText.text = version.content
        dateText.text = formatDateTime(version.createdAt)
        summaryText.text = version.changeSummary ?: "No summary available"

        AlertDialog.Builder(this)
            .setTitle("Version ${version.versionNumber} Details")
            .setView(dialogView)
            .setPositiveButton(R.string.cancel, null)
            .show()
    }

    private fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
