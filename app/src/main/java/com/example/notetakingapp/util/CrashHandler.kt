package com.example.notetakingapp.util

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Global crash handler to catch and log unhandled exceptions
 * Saves crash reports to internal storage for debugging
 */
class CrashHandler private constructor(
    private val context: Context
) : Thread.UncaughtExceptionHandler {

    companion object {
        private const val TAG = "CrashHandler"
        private const val CRASH_REPORT_DIR = "crash_reports"
        private const val MAX_REPORTS = 20
        
        @Volatile
        private var INSTANCE: CrashHandler? = null

        fun getInstance(context: Context): CrashHandler {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CrashHandler(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val defaultExceptionHandler: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())
    private val crashReportDir = File(context.filesDir, CRASH_REPORT_DIR)

    /**
     * Initialize the crash handler
     */
    fun initialize() {
        Thread.setDefaultUncaughtExceptionHandler(this)
        
        // Create crash report directory if it doesn't exist
        if (!crashReportDir.exists()) {
            crashReportDir.mkdirs()
        }
        
        Log.d(TAG, "CrashHandler initialized")
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            Log.e(TAG, "Uncaught exception in thread ${thread.name}", throwable)
            
            // Save crash report
            val reportFile = saveCrashReport(thread, throwable)
            
            Log.e(TAG, "Crash report saved to: ${reportFile?.absolutePath}")
            
            // You could also send the report to a remote server here
            // sendCrashReport(reportFile)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error handling crash", e)
        } finally {
            // Let the default handler deal with this too (shows system crash dialog)
            defaultExceptionHandler?.uncaughtException(thread, throwable)
        }
    }

    /**
     * Save crash report to file
     */
    private fun saveCrashReport(thread: Thread, throwable: Throwable): File? {
        return try {
            val timestamp = dateFormat.format(Date())
            val fileName = "crash_${timestamp}.txt"
            val reportFile = File(crashReportDir, fileName)
            
            FileWriter(reportFile).use { writer ->
                writer.appendLine("=====================================")
                writer.appendLine("CRASH REPORT")
                writer.appendLine("=====================================")
                writer.appendLine("")
                
                // Device information
                writer.appendLine("DEVICE INFORMATION:")
                writer.appendLine("  Brand: ${Build.BRAND}")
                writer.appendLine("  Model: ${Build.MODEL}")
                writer.appendLine("  Manufacturer: ${Build.MANUFACTURER}")
                writer.appendLine("  Device: ${Build.DEVICE}")
                writer.appendLine("  Product: ${Build.PRODUCT}")
                writer.appendLine("  Android Version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                writer.appendLine("  Build ID: ${Build.DISPLAY}")
                writer.appendLine("")
                
                // App information
                try {
                    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                    writer.appendLine("APP INFORMATION:")
                    writer.appendLine("  Package: ${context.packageName}")
                    writer.appendLine("  Version: ${packageInfo.versionName}")
                    writer.appendLine("  Version Code: ${packageInfo.versionCode}")
                    writer.appendLine("")
                } catch (e: Exception) {
                    Log.e(TAG, "Error getting package info", e)
                }
                
                // Thread information
                writer.appendLine("THREAD INFORMATION:")
                writer.appendLine("  Thread Name: ${thread.name}")
                writer.appendLine("  Thread ID: ${thread.id}")
                writer.appendLine("")
                
                // Exception information
                writer.appendLine("EXCEPTION:")
                writer.appendLine("  Type: ${throwable.javaClass.name}")
                writer.appendLine("  Message: ${throwable.message ?: "N/A"}")
                writer.appendLine("")
                
                // Stack trace
                writer.appendLine("STACK TRACE:")
                throwable.stackTrace.forEach { element ->
                    writer.appendLine("  at $element")
                }
                writer.appendLine("")
                
                // Cause (if any)
                var cause = throwable.cause
                while (cause != null) {
                    writer.appendLine("CAUSED BY:")
                    writer.appendLine("  Type: ${cause.javaClass.name}")
                    writer.appendLine("  Message: ${cause.message ?: "N/A"}")
                    cause.stackTrace.forEach { element ->
                        writer.appendLine("  at $element")
                    }
                    writer.appendLine("")
                    cause = cause.cause
                }
                
                writer.appendLine("=====================================")
                writer.appendLine("END OF REPORT")
                writer.appendLine("=====================================")
            }
            
            // Clean up old reports
            cleanupOldReports()
            
            reportFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save crash report", e)
            null
        }
    }

    /**
     * Clean up old crash reports, keeping only the most recent ones
     */
    private fun cleanupOldReports() {
        try {
            val reports = crashReportDir.listFiles { file ->
                file.name.endsWith(".txt") && file.name.startsWith("crash_")
            } ?: return
            
            if (reports.size > MAX_REPORTS) {
                val sortedReports = reports.sortedBy { it.lastModified() }
                val reportsToDelete = sortedReports.take(reports.size - MAX_REPORTS)
                
                reportsToDelete.forEach { file ->
                    if (file.delete()) {
                        Log.d(TAG, "Deleted old crash report: ${file.name}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up old reports", e)
        }
    }

    /**
     * Get list of crash report files
     */
    fun getCrashReports(): List<File> {
        return crashReportDir.listFiles { file ->
            file.name.endsWith(".txt") && file.name.startsWith("crash_")
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    /**
     * Delete all crash reports
     */
    fun clearAllReports() {
        try {
            val reports = crashReportDir.listFiles()
            reports?.forEach { it.delete() }
            Log.d(TAG, "All crash reports cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing crash reports", e)
        }
    }
}
