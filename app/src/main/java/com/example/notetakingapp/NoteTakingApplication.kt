package com.example.notetakingapp

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.notetakingapp.util.BackupScheduler
import com.example.notetakingapp.util.CrashHandler
import com.example.notetakingapp.util.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Custom Application class to handle global theme initialization and background services
 */
class NoteTakingApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        
        // Initialize crash handler first to catch any startup errors
        initializeCrashHandler()
        
        applyThemeOnStartup()
        initializeAutoBackup()
    }

    /**
     * Initialize global crash handler
     */
    private fun initializeCrashHandler() {
        try {
            val crashHandler = CrashHandler.getInstance(this)
            crashHandler.initialize()
        } catch (e: Exception) {
            // If crash handler fails, log but continue
            android.util.Log.e("NoteTakingApplication", "Failed to initialize crash handler", e)
        }
    }

    /**
     * Applies the saved theme mode when the app starts
     */
    private fun applyThemeOnStartup() {
        CoroutineScope(Dispatchers.Main).launch {
            val preferencesManager = PreferencesManager.getInstance(this@NoteTakingApplication)
            val themeMode = preferencesManager.getThemeMode()
            applyTheme(themeMode)
        }
    }

    /**
     * Applies the given theme mode globally
     */
    fun applyTheme(themeMode: String) {
        val nightMode = when (themeMode) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    /**
     * Initialize auto-backup scheduler based on user preferences
     */
    private fun initializeAutoBackup() {
        try {
            val backupScheduler = BackupScheduler.getInstance(this)
            backupScheduler.scheduleAutoBackup()
        } catch (e: Exception) {
            // Log error but don't crash the app
            android.util.Log.e("NoteTakingApplication", "Failed to initialize auto-backup", e)
        }
    }
}
