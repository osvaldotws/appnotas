package com.example.notetakingapp.ui

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.example.notetakingapp.R
import com.example.notetakingapp.data.model.Attachment
import java.io.File
import java.text.DecimalFormat

/**
 * Adapter for displaying note attachments (images)
 */
class AttachmentAdapter(
    private val onItemClick: (Attachment) -> Unit,
    private val onDeleteClick: (Attachment) -> Unit
) : ListAdapter<Attachment, AttachmentAdapter.AttachmentViewHolder>(AttachmentDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttachmentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_attachment, parent, false)
        return AttachmentViewHolder(view)
    }

    override fun onBindViewHolder(holder: AttachmentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AttachmentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val attachmentImage: ImageView = itemView.findViewById(R.id.attachmentImage)
        private val attachmentName: TextView = itemView.findViewById(R.id.attachmentName)
        private val attachmentSize: TextView = itemView.findViewById(R.id.attachmentSize)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

        fun bind(attachment: Attachment) {
            // Load thumbnail
            val file = File(attachment.uri)
            if (file.exists()) {
                attachmentImage.load(file) {
                    crossfade(true)
                    transformations(RoundedCornersTransformation(8f))
                    placeholder(R.drawable.ic_note)
                    error(R.drawable.ic_note)
                }
            } else {
                attachmentImage.setImageResource(R.drawable.ic_note)
            }

            // Set file name
            attachmentName.text = attachment.fileName ?: itemView.context.getString(R.string.attachment_label)

            // Set file size
            attachmentSize.text = formatFileSize(attachment.fileSize)

            // Click listeners
            itemView.setOnClickListener {
                onItemClick(attachment)
            }

            btnDelete.setOnClickListener {
                onDeleteClick(attachment)
            }
        }

        private fun formatFileSize(sizeBytes: Long): String {
            if (sizeBytes <= 0) return "0 " + itemView.context.getString(R.string.bytes_short)
            val units = arrayOf(itemView.context.getString(R.string.bytes_short), itemView.context.getString(R.string.kilobytes_short), itemView.context.getString(R.string.megabytes_short), itemView.context.getString(R.string.gigabytes_short))
            val digitGroups = (Math.log10(sizeBytes.toDouble()) / Math.log10(1024.0)).toInt()
            val formatter = DecimalFormat("#,##0.#")
            return formatter.format(sizeBytes / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
        }
    }

    class AttachmentDiffCallback : DiffUtil.ItemCallback<Attachment>() {
        override fun areItemsTheSame(oldItem: Attachment, newItem: Attachment): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Attachment, newItem: Attachment): Boolean {
            return oldItem == newItem
        }
    }
}
