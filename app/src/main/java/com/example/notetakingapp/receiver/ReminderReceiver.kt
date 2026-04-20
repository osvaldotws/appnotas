package com.example.notetakingapp.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.notetakingapp.MainActivity
import com.example.notetakingapp.R
import com.example.notetakingapp.data.local.AppDatabase
import com.example.notetakingapp.util.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * BroadcastReceiver to handle reminder notifications
 */
class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "reminder_notifications"
        const val EXTRA_NOTE_ID = "note_id"
        const val EXTRA_NOTE_TITLE = "note_title"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(EXTRA_NOTE_ID, 0)
        val noteTitle = intent.getStringExtra(EXTRA_NOTE_TITLE) ?: context.getString(R.string.reminder_label)

        if (noteId > 0) {
            // Check if notifications are enabled
            val preferencesManager = PreferencesManager.getInstance(context)
            val notificationsEnabled = runBlocking {
                preferencesManager.getReminderNotificationsEnabled()
            }

            if (notificationsEnabled) {
                showNotification(context, noteId, noteTitle, preferencesManager)
            }
        }
    }

    private fun showNotification(
        context: Context,
        noteId: Long,
        noteTitle: String,
        preferencesManager: PreferencesManager
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Check vibration preference
        val vibrationEnabled = runBlocking {
            preferencesManager.getNotificationVibration()
        }

        // Create notification channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.note_reminders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notifications_for_note_reminders)
                enableVibration(vibrationEnabled)
                enableLights(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Create intent to open the note
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_note_id", noteId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build notification
        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_note)
            .setContentTitle(context.getString(R.string.note_reminder_channel))
            .setContentText(noteTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(noteTitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        // Apply vibration if enabled
        if (vibrationEnabled) {
            notificationBuilder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        val notification = notificationBuilder.build()

        // Show notification with unique ID
        notificationManager.notify(noteId.toInt(), notification)
    }
}
