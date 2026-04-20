package com.example.notetakingapp.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for recording and playing audio
 */
class AudioRecorderHelper(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentRecordingPath: String? = null
    private var isRecording = false
    private var startTime: Long = 0

    /**
     * Get the directory for storing audio recordings
     */
    private fun getAudioDir(): File {
        val dir = File(context.filesDir, "audio_recordings")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Create a unique file path for audio recording
     */
    fun createAudioFilePath(): String {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "AUDIO_${timeStamp}.m4a"
        return File(getAudioDir(), fileName).absolutePath
    }

    /**
     * Start recording audio
     */
    fun startRecording(outputFile: String): Boolean {
        return try {
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outputFile)

                prepare()
                start()
            }

            currentRecordingPath = outputFile
            isRecording = true
            startTime = System.currentTimeMillis()
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        } catch (e: IllegalStateException) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Stop recording audio
     */
    fun stopRecording(): String? {
        return try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false

            val duration = System.currentTimeMillis() - startTime
            currentRecordingPath?.let { path ->
                // Store duration in metadata if needed
                Pair(path, duration)
            }
            currentRecordingPath
        } catch (e: Exception) {
            e.printStackTrace()
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
            null
        }
    }

    /**
     * Cancel current recording and delete the file
     */
    fun cancelRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false

            // Delete the recorded file
            currentRecordingPath?.let { path ->
                File(path).delete()
            }
            currentRecordingPath = null
        } catch (e: Exception) {
            e.printStackTrace()
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
        }
    }

    /**
     * Check if currently recording
     */
    fun isCurrentlyRecording(): Boolean = isRecording

    /**
     * Get current recording duration in milliseconds
     */
    fun getCurrentRecordingDuration(): Long {
        return if (isRecording && startTime > 0) {
            System.currentTimeMillis() - startTime
        } else {
            0
        }
    }

    /**
     * Format duration to readable string (MM:SS or HH:MM:SS)
     */
    fun formatDuration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Start playing an audio file
     */
    fun startPlayback(filePath: String, onComplete: (() -> Unit)? = null): Boolean {
        return try {
            // Release any existing player
            releasePlayer()

            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                start()

                setOnCompletionListener {
                    releasePlayer()
                    onComplete?.invoke()
                }

                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    true
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Pause playback
     */
    fun pausePlayback() {
        mediaPlayer?.pause()
    }

    /**
     * Resume playback
     */
    fun resumePlayback() {
        mediaPlayer?.start()
    }

    /**
     * Stop playback
     */
    fun stopPlayback() {
        releasePlayer()
    }

    /**
     * Check if currently playing
     */
    fun isCurrentlyPlaying(): Boolean {
        return mediaPlayer?.isPlaying == true
    }

    /**
     * Get current playback position
     */
    fun getCurrentPosition(): Int {
        return mediaPlayer?.currentPosition ?: 0
    }

    /**
     * Get total duration of current audio
     */
    fun getDuration(): Int {
        return mediaPlayer?.duration ?: 0
    }

    /**
     * Seek to position
     */
    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
    }

    /**
     * Release media player resources
     */
    private fun releasePlayer() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
    }

    /**
     * Clean up all resources
     */
    fun release() {
        if (isRecording) {
            stopRecording()
        }
        releasePlayer()
    }

    /**
     * Delete an audio file
     */
    fun deleteAudioFile(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Get file size in bytes
     */
    fun getFileSize(filePath: String): Long {
        return try {
            File(filePath).length()
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Check if file exists
     */
    fun fileExists(filePath: String): Boolean {
        return File(filePath).exists()
    }
}
