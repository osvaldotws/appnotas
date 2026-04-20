package com.example.notetakingapp.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.R
import com.example.notetakingapp.data.model.NoteVersion
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying note version history
 */
class VersionHistoryAdapter(
    private val onRestoreClick: (NoteVersion) -> Unit,
    private val onViewDetailsClick: (NoteVersion) -> Unit
) : ListAdapter<NoteVersion, VersionHistoryAdapter.VersionViewHolder>(VersionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VersionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_version, parent, false)
        return VersionViewHolder(view)
    }

    override fun onBindViewHolder(holder: VersionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VersionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val versionNumberText: TextView = itemView.findViewById(R.id.versionNumberText)
        private val versionDateText: TextView = itemView.findViewById(R.id.versionDateText)
        private val versionSummaryText: TextView = itemView.findViewById(R.id.versionSummaryText)
        private val versionTitleText: TextView = itemView.findViewById(R.id.versionTitleText)
        private val btnRestore: MaterialButton = itemView.findViewById(R.id.btnRestore)
        private val btnViewDetails: MaterialButton = itemView.findViewById(R.id.btnViewDetails)

        fun bind(version: NoteVersion) {
            versionNumberText.text = "Version ${version.versionNumber}"
            versionDateText.text = formatDateTime(version.createdAt)
            versionTitleText.text = version.title
            versionSummaryText.text = version.changeSummary ?: if (version.isAutoSaved) {
                itemView.context.getString(R.string.auto_saved)
            } else {
                itemView.context.getString(R.string.manual_snapshot)
            }

            btnRestore.setOnClickListener {
                onRestoreClick(version)
            }

            btnViewDetails.setOnClickListener {
                onViewDetailsClick(version)
            }
        }

        private fun formatDateTime(timestamp: Long): String {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }

    class VersionDiffCallback : DiffUtil.ItemCallback<NoteVersion>() {
        override fun areItemsTheSame(oldItem: NoteVersion, newItem: NoteVersion): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: NoteVersion, newItem: NoteVersion): Boolean {
            return oldItem == newItem
        }
    }
}
