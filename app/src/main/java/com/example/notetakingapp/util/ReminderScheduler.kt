package com.example.notetakingapp.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.notetakingapp.receiver.ReminderReceiver
import java.util.*

private const val TAG = "ReminderScheduler"

/**
 * Enhanced utility class to schedule and manage reminder notifications with recurrence support
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Schedule a reminder notification for a note
     */
    fun scheduleReminder(noteId: Long, noteTitle: String, reminderTime: Long, recurrenceRule: String? = null) {
        val currentTime = System.currentTimeMillis()

        // Don't schedule if reminder time is in the past (unless it's recurring)
        if (reminderTime <= currentTime && recurrenceRule.isNullOrEmpty()) {
            Log.w(TAG, "Reminder time is in the past and not recurring")
            return
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_NOTE_ID, noteId)
            putExtra(ReminderReceiver.EXTRA_NOTE_TITLE, noteTitle)
            if (!recurrenceRule.isNullOrEmpty()) {
                putExtra("RECURRENCE_RULE", recurrenceRule)
            }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Set the alarm
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
                )
            }
            Log.d(TAG, "Scheduled reminder for note $noteId at ${formatDate(reminderTime)}")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for scheduling alarm", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling reminder", e)
        }
    }

    /**
     * Schedule a recurring reminder based on iCalendar RRULE
     * Supports: DAILY, WEEKLY, MONTHLY, YEARLY with optional INTERVAL and COUNT
     */
    fun scheduleRecurringReminder(noteId: Long, noteTitle: String, startTime: Long, recurrenceRule: String) {
        try {
            val recurrenceInfo = parseRecurrenceRule(recurrenceRule)
            if (recurrenceInfo == null) {
                Log.e(TAG, "Failed to parse recurrence rule: $recurrenceRule")
                return
            }

            val (frequency, interval, count, untilDate) = recurrenceInfo

            // Calculate next occurrence
            val nextOccurrence = calculateNextOccurrence(startTime, frequency, interval)
            if (nextOccurrence <= System.currentTimeMillis()) {
                Log.w(TAG, "Next occurrence is in the past")
                return
            }

            // Schedule the first occurrence
            scheduleReminder(noteId, noteTitle, nextOccurrence, recurrenceRule)

            Log.d(TAG, "Scheduled recurring reminder: $frequency every $interval units, next: ${formatDate(nextOccurrence)}")
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling recurring reminder", e)
        }
    }

    /**
     * Reschedule a recurring reminder after it fires
     */
    fun rescheduleRecurringReminder(noteId: Long, noteTitle: String, lastTriggerTime: Long, recurrenceRule: String) {
        try {
            val recurrenceInfo = parseRecurrenceRule(recurrenceRule)
            if (recurrenceInfo == null) {
                Log.e(TAG, "Failed to parse recurrence rule for rescheduling")
                return
            }

            val (frequency, interval, count, untilDate) = recurrenceInfo

            // Check if we've reached the end date
            if (untilDate != null && lastTriggerTime >= untilDate) {
                Log.d(TAG, "Recurrence ended - reached until date")
                return
            }

            // Check if we've reached the count limit
            if (count != null) {
                // In a real implementation, you'd track how many times it has fired
                // For now, we'll just check against a stored count
                val currentCount = getFiredCount(noteId)
                if (currentCount >= count) {
                    Log.d(TAG, "Recurrence ended - reached count limit")
                    return
                }
                incrementFiredCount(noteId)
            }

            // Calculate next occurrence from last trigger time
            val nextOccurrence = calculateNextOccurrence(lastTriggerTime, frequency, interval)

            // Check if next occurrence is beyond until date
            if (untilDate != null && nextOccurrence > untilDate) {
                Log.d(TAG, "Next occurrence is beyond until date, not scheduling")
                return
            }

            // Schedule next occurrence
            scheduleReminder(noteId, noteTitle, nextOccurrence, recurrenceRule)
            Log.d(TAG, "Rescheduled recurring reminder for ${formatDate(nextOccurrence)}")
        } catch (e: Exception) {
            Log.e(TAG, "Error rescheduling recurring reminder", e)
        }
    }

    /**
     * Cancel a scheduled reminder
     */
    fun cancelReminder(noteId: Long) {
        try {
            val intent = Intent(context, ReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                noteId.toInt(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            pendingIntent?.let {
                alarmManager.cancel(it)
                it.cancel()
                Log.d(TAG, "Cancelled reminder for note $noteId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling reminder", e)
        }
    }

    /**
     * Reschedule a reminder (cancel and schedule again)
     */
    fun rescheduleReminder(noteId: Long, noteTitle: String, reminderTime: Long, recurrenceRule: String? = null) {
        cancelReminder(noteId)
        if (reminderTime > System.currentTimeMillis()) {
            if (!recurrenceRule.isNullOrEmpty()) {
                scheduleRecurringReminder(noteId, noteTitle, reminderTime, recurrenceRule)
            } else {
                scheduleReminder(noteId, noteTitle, reminderTime)
            }
        }
    }

    /**
     * Parse iCalendar RRULE format
     * Examples:
     * - FREQ=DAILY;INTERVAL=2
     * - FREQ=WEEKLY;COUNT=10
     * - FREQ=MONTHLY;INTERVAL=3;UNTIL=20241231T235959Z
     */
    private fun parseRecurrenceRule(rule: String): RecurrenceInfo? {
        try {
            val parts = rule.split(";")
            var frequency: RecurrenceFrequency? = null
            var interval = 1
            var count: Int? = null
            var untilDate: Long? = null

            for (part in parts) {
                val (key, value) = part.split("=").let {
                    if (it.size == 2) Pair(it[0], it[1]) else return null
                }

                when (key.trim()) {
                    "FREQ" -> {
                        frequency = when (value.trim().uppercase()) {
                            "DAILY" -> RecurrenceFrequency.DAILY
                            "WEEKLY" -> RecurrenceFrequency.WEEKLY
                            "MONTHLY" -> RecurrenceFrequency.MONTHLY
                            "YEARLY" -> RecurrenceFrequency.YEARLY
                            else -> return null
                        }
                    }
                    "INTERVAL" -> interval = value.toIntOrNull() ?: 1
                    "COUNT" -> count = value.toIntOrNull()
                    "UNTIL" -> untilDate = parseUntilDate(value.trim())
                }
            }

            return if (frequency != null) {
                RecurrenceInfo(frequency, interval, count, untilDate)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing recurrence rule", e)
            return null
        }
    }

    /**
     * Parse UNTIL date from iCalendar format (YYYYMMDDTHHmmSSZ)
     */
    private fun parseUntilDate(dateString: String): Long? {
        return try {
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            if (dateString.length >= 8) {
                val year = dateString.substring(0, 4).toInt()
                val month = dateString.substring(4, 6).toInt() - 1
                val day = dateString.substring(6, 8).toInt()
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, day)

                if (dateString.length >= 15) {
                    val hour = dateString.substring(9, 11).toInt()
                    val minute = dateString.substring(11, 13).toInt()
                    val second = dateString.substring(13, 15).toInt()
                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, second)
                }
                calendar.timeInMillis
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing until date", e)
            null
        }
    }

    /**
     * Calculate next occurrence based on frequency and interval
     */
    private fun calculateNextOccurrence(lastTime: Long, frequency: RecurrenceFrequency, interval: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = lastTime

        when (frequency) {
            RecurrenceFrequency.DAILY -> calendar.add(Calendar.DAY_OF_YEAR, interval)
            RecurrenceFrequency.WEEKLY -> calendar.add(Calendar.WEEK_OF_YEAR, interval)
            RecurrenceFrequency.MONTHLY -> calendar.add(Calendar.MONTH, interval)
            RecurrenceFrequency.YEARLY -> calendar.add(Calendar.YEAR, interval)
        }

        return calendar.timeInMillis
    }

    /**
     * Get number of times a recurring reminder has fired
     */
    private fun getFiredCount(noteId: Long): Int {
        val prefs = context.getSharedPreferences("reminder_counts", Context.MODE_PRIVATE)
        return prefs.getInt("fired_count_$noteId", 0)
    }

    /**
     * Increment fired count for a recurring reminder
     */
    private fun incrementFiredCount(noteId: Long) {
        val prefs = context.getSharedPreferences("reminder_counts", Context.MODE_PRIVATE)
        val currentCount = getFiredCount(noteId)
        prefs.edit().putInt("fired_count_$noteId", currentCount + 1).apply()
    }

    /**
     * Reset fired count for a note
     */
    fun resetFiredCount(noteId: Long) {
        val prefs = context.getSharedPreferences("reminder_counts", Context.MODE_PRIVATE)
        prefs.edit().remove("fired_count_$noteId").apply()
    }

    /**
     * Create a human-readable recurrence description
     */
    fun getRecurrenceDescription(recurrenceRule: String): String {
        val info = parseRecurrenceRule(recurrenceRule) ?: return "Unknown recurrence"

        return when (info.frequency) {
            RecurrenceFrequency.DAILY -> {
                if (info.interval == 1) "Daily" else "Every ${info.interval} days"
            }
            RecurrenceFrequency.WEEKLY -> {
                if (info.interval == 1) "Weekly" else "Every ${info.interval} weeks"
            }
            RecurrenceFrequency.MONTHLY -> {
                if (info.interval == 1) "Monthly" else "Every ${info.interval} months"
            }
            RecurrenceFrequency.YEARLY -> {
                if (info.interval == 1) "Yearly" else "Every ${info.interval} years"
            }
        }.let { base ->
            val extras = mutableListOf<String>()
            if (info.count != null) extras.add("${info.count} times")
            if (info.untilDate != null) extras.add("until ${formatDate(info.untilDate)}")
            if (extras.isNotEmpty()) "$base (${extras.joinToString(", ")})" else base
        }
    }

    /**
     * Helper function to create common recurrence rules
     */
    companion object {
        fun createDailyRule(interval: Int = 1): String = "FREQ=DAILY;INTERVAL=$interval"
        fun createWeeklyRule(interval: Int = 1): String = "FREQ=WEEKLY;INTERVAL=$interval"
        fun createMonthlyRule(interval: Int = 1): String = "FREQ=MONTHLY;INTERVAL=$interval"
        fun createYearlyRule(interval: Int = 1): String = "FREQ=YEARLY;INTERVAL=$interval"
        fun createRuleWithCount(frequency: String, interval: Int, count: Int): String =
            "FREQ=$frequency;INTERVAL=$interval;COUNT=$count"
        fun createRuleWithUntil(frequency: String, interval: Int, untilDate: Long): String {
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            calendar.timeInMillis = untilDate
            val dateString = String.format(
                "%04d%02d%02dT%02d%02d%02dZ",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                calendar.get(Calendar.SECOND)
            )
            return "FREQ=$frequency;INTERVAL=$interval;UNTIL=$dateString"
        }
    }

    /**
     * Check if exact alarms are available
     */
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Format timestamp to readable date
     */
    private fun formatDate(timestamp: Long): String {
        return android.text.format.DateFormat.format("yyyy-MM-dd HH:mm:ss", timestamp).toString()
    }

    data class RecurrenceInfo(
        val frequency: RecurrenceFrequency,
        val interval: Int,
        val count: Int?,
        val untilDate: Long?
    )

    enum class RecurrenceFrequency {
        DAILY, WEEKLY, MONTHLY, YEARLY
    }
}
