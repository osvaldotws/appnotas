package com.example.notetakingapp.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.R
import com.example.notetakingapp.data.model.Attachment
import com.example.notetakingapp.util.AudioRecorderHelper
import java.io.File

/**
 * Adapter for displaying audio recordings in a note
 */
class AudioRecordingAdapter(
    private val context: android.content.Context,
    private val onPlayPauseClick: (Attachment) -> Unit,
    private val onDeleteClick: (Attachment) -> Unit
) : ListAdapter<Attachment, AudioRecordingAdapter.AudioRecordingViewHolder>(AudioRecordingDiffCallback()) {

    private val audioHelper = AudioRecorderHelper(context)
    private var currentlyPlayingPosition: Int = -1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AudioRecordingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_audio_recording, parent, false)
        return AudioRecordingViewHolder(view)
    }

    override fun onBindViewHolder(holder: AudioRecordingViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    inner class AudioRecordingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val audioIcon: ImageView = itemView.findViewById(R.id.audioIcon)
        private val audioFileName: TextView = itemView.findViewById(R.id.audioFileName)
        private val audioDuration: TextView = itemView.findViewById(R.id.audioDuration)
        private val btnPlayPause: ImageButton = itemView.findViewById(R.id.btnPlayPause)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

        fun bind(attachment: Attachment, position: Int) {
            // Set file name
            audioFileName.text = attachment.fileName ?: context.getString(R.string.audio_recording)

            // Calculate and display duration from file metadata or estimate
            val durationMs = attachment.metadata?.toLongOrNull() ?: 0
            audioDuration.text = if (durationMs > 0) {
                audioHelper.formatDuration(durationMs)
            } else {
                // Estimate from file size (rough approximation)
                "~${audioHelper.formatDuration(estimateDurationFromSize(attachment.fileSize))}"
            }

            // Update play/pause icon
            updatePlayPauseIcon(position)

            // Click listeners
            btnPlayPause.setOnClickListener {
                if (currentlyPlayingPosition == position) {
                    // Currently playing this file, pause it
                    audioHelper.pausePlayback()
                    currentlyPlayingPosition = -1
                } else {
                    // Stop any current playback
                    if (currentlyPlayingPosition != -1) {
                        notifyItemChanged(currentlyPlayingPosition)
                    }
                    
                    // Start playing this file
                    val success = audioHelper.startPlayback(attachment.uri) {
                        // Playback completed
                        currentlyPlayingPosition = -1
                        notifyItemChanged(position)
                    }
                    
                    if (success) {
                        currentlyPlayingPosition = position
                        onPlayPauseClick(attachment)
                    }
                }
                updatePlayPauseIcon(if (currentlyPlayingPosition == position) position else -1)
            }

            btnDelete.setOnClickListener {
                // Stop playback if deleting currently playing item
                if (currentlyPlayingPosition == position) {
                    audioHelper.stopPlayback()
                    currentlyPlayingPosition = -1
                }
                onDeleteClick(attachment)
            }

            itemView.setOnClickListener {
                btnPlayPause.callOnClick()
            }
        }

        private fun updatePlayPauseIcon(position: Int) {
            if (position == currentlyPlayingPosition && audioHelper.isCurrentlyPlaying()) {
                btnPlayPause.setImageResource(android.R.drawable.ic_media_pause)
            } else {
                btnPlayPause.setImageResource(android.R.drawable.ic_media_play)
            }
        }

        private fun estimateDurationFromSize(fileSize: Long): Long {
            // Rough estimate: AAC at 128kbps = ~16KB per second
            val bytesPerSecond = 16 * 1024L
            return (fileSize / bytesPerSecond) * 1000 // Convert to milliseconds
        }
    }

    /**
     * Clean up resources
     */
    fun release() {
        audioHelper.release()
    }

    class AudioRecordingDiffCallback : DiffUtil.ItemCallback<Attachment>() {
        override fun areItemsTheSame(oldItem: Attachment, newItem: Attachment): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Attachment, newItem: Attachment): Boolean {
            return oldItem == newItem
        }
    }
}
