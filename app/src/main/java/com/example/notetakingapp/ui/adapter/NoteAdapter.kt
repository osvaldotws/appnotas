package com.example.notetakingapp.ui.adapter

import android.graphics.Color
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.R
import com.example.notetakingapp.data.model.Note
import com.example.notetakingapp.util.MarkdownUtils
import com.example.notetakingapp.util.NoteStatisticsUtils
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.text.format.DateUtils

class NoteAdapter(
    private val onItemClick: (Note) -> Unit,
    private val onLongClick: (Note) -> Boolean,
    private val showMarkdownPreview: Boolean = true,
    private val isInMultiSelectMode: () -> Boolean = { false },
    private val onNoteSelected: ((Note, Boolean) -> Unit)? = null,
    private val isGridView: Boolean = false
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {

    companion object {
        const val VIEW_TYPE_LIST = 0
        const val VIEW_TYPE_GRID = 1
        private const val MARKDOWN_PREVIEW_MAX_LENGTH = 200
        private const val PLAIN_TEXT_PREVIEW_MAX_LENGTH = 150
    }

    override fun getItemViewType(position: Int): Int {
        return if (isGridView) VIEW_TYPE_GRID else VIEW_TYPE_LIST
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val layoutRes = if (viewType == VIEW_TYPE_GRID) {
            R.layout.item_note_grid
        } else {
            R.layout.item_note
        }
        val view = LayoutInflater.from(parent.context)
            .inflate(layoutRes, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    /**
     * Update grid/list mode and refresh
     */
    fun setGridViewMode(isGrid: Boolean) {
        // This requires recreating the adapter with new isGridView value
        // Handled by MainActivity
    }

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val selectionCheckBox: CheckBox = itemView.findViewById(R.id.selectionCheckBox)
        private val titleTextView: TextView = itemView.findViewById(R.id.noteTitleTextView)
        private val contentTextView: TextView = itemView.findViewById(R.id.noteContentTextView)
        private val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        private val pinIconImageView: ImageView = itemView.findViewById(R.id.pinIconImageView)
        private val tagsChipGroup: ChipGroup = itemView.findViewById(R.id.tagsChipGroup)
        
        // New indicator views
        private val archivedIcon: ImageView? = itemView.findViewById(R.id.archivedIconImageView)
        private val encryptedIcon: ImageView? = itemView.findViewById(R.id.encryptedIconImageView)
        private val privateIcon: ImageView? = itemView.findViewById(R.id.privateIconImageView)
        private val attachmentIcon: ImageView? = itemView.findViewById(R.id.attachmentIconImageView)
        private val reminderIcon: ImageView? = itemView.findViewById(R.id.reminderIconImageView)
        private val statsTextView: TextView? = itemView.findViewById(R.id.statsTextView)

        fun bind(note: Note) {
            // Show/hide selection checkbox based on multi-select mode
            selectionCheckBox.visibility = if (isInMultiSelectMode()) View.VISIBLE else View.GONE
            selectionCheckBox.isChecked = onNoteSelected?.let { 
                // This will be set by the activity - we just check state
                false 
            } ?: false
            
            // Handle checkbox click
            selectionCheckBox.setOnCheckedChangeListener { _, isChecked ->
                onNoteSelected?.invoke(note, isChecked)
            }
            
            titleTextView.text = note.title
            
            // Render content with markdown support if enabled
            if (showMarkdownPreview && MarkdownUtils.isMarkdown(note.content)) {
                try {
                    val context = itemView.context
                    val markwon = MarkdownUtils.getMarkwon(context)
                    val previewText = if (note.content.length > MARKDOWN_PREVIEW_MAX_LENGTH) {
                        note.content.take(MARKDOWN_PREVIEW_MAX_LENGTH) + "..."
                    } else {
                        note.content
                    }
                    val spanned = markwon.toMarkdown(previewText)
                    contentTextView.text = spanned
                } catch (e: Exception) {
                    // Fallback to plain text
                    contentTextView.text = getPreviewText(note.content)
                }
            } else {
                contentTextView.text = getPreviewText(note.content)
            }

            // Format date with relative time when recent
            val now = System.currentTimeMillis()
            val diff = now - note.updatedAt

            dateTextView.text = if (diff < DateUtils.WEEK_IN_MILLIS) {
                // Use relative time for recent notes (e.g., "2 hours ago")
                DateUtils.getRelativeTimeSpanString(
                    note.updatedAt,
                    now,
                    DateUtils.MINUTE_IN_MILLIS
                ).toString()
            } else {
                // Use full date format for older notes
                val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                dateFormat.format(Date(note.updatedAt))
            }

            // Show/hide pin icon
            pinIconImageView.visibility = if (note.isPinned) View.VISIBLE else View.GONE

            // Show status indicators
            updateStatusIndicators(note)
            
            // Show statistics if available
            updateStatsDisplay(note)

            // Set card background color with error handling
            try {
                if (note.color.isNotBlank() && note.color != "#FFFFFF") {
                    itemView.setBackgroundColor(Color.parseColor(note.color))
                } else {
                    itemView.setBackgroundColor(Color.TRANSPARENT)
                }
            } catch (e: Exception) {
                itemView.setBackgroundColor(Color.TRANSPARENT)
            }

            // Handle click events
            itemView.setOnClickListener { onItemClick(note) }
            itemView.setOnLongClickListener { onLongClick(note) }
        }
        
        private fun updateStatusIndicators(note: Note) {
            // Archived indicator
            archivedIcon?.visibility = if (note.isArchived) View.VISIBLE else View.GONE
            
            // Encrypted indicator
            encryptedIcon?.visibility = if (note.isEncrypted) View.VISIBLE else View.GONE
            
            // Private indicator
            privateIcon?.visibility = if (note.isPrivate) View.VISIBLE else View.GONE
            
            // Attachment indicator
            attachmentIcon?.visibility = if (!note.attachments.isNullOrEmpty()) View.VISIBLE else View.GONE
            
            // Reminder indicator
            reminderIcon?.visibility = if (note.reminderDate != null && note.reminderDate!! > System.currentTimeMillis()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        }
        
        private fun updateStatsDisplay(note: Note) {
            if (statsTextView != null && note.wordCount > 0) {
                val readTime = NoteStatisticsUtils.formatReadingTime(note.estimatedReadTime)
                statsTextView.text = "${note.wordCount} words • $readTime"
                statsTextView.visibility = View.VISIBLE
            } else {
                statsTextView?.visibility = View.GONE
            }
        }
        
        private fun getPreviewText(content: String): String {
            // Strip markdown syntax for preview
            val plainText = if (MarkdownUtils.isMarkdown(content)) {
                MarkdownUtils.stripMarkdown(content)
            } else {
                content
            }
            
            // Limit preview length
            return if (plainText.length > PLAIN_TEXT_PREVIEW_MAX_LENGTH) {
                plainText.take(PLAIN_TEXT_PREVIEW_MAX_LENGTH) + "..."
            } else {
                plainText
            }
        }
    }

    class NoteDiffCallback : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem == newItem
        }
    }
}
