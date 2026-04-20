package com.example.notetakingapp.util

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity

/**
 * Helper class for implementing security best practices in Android activities
 */
object SecurityHelper {

    /**
     * Apply security flags to prevent screenshots and screen recording
     * Should be called in Activity.onCreate() before setContentView()
     */
    fun applySecureFlags(activity: Activity, preventScreenshots: Boolean = true) {
        if (preventScreenshots) {
            // Prevent screenshots and screen recordings
            activity.window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        
        // Note: sensitiveContent flag is only available in Android 14+ (API 34+)
        // Currently disabled for compatibility with lower API levels
    }

    /**
     * Remove secure flags (useful for activities that don't need them)
     */
    fun removeSecureFlags(activity: Activity) {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    /**
     * Check if the app is running on an emulator
     */
    fun isRunningOnEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for x86")
            || Build.MANUFACTURER.contains("Genymotion")
            || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
            || "google_sdk" == Build.PRODUCT
    }

    /**
     * Validate password strength
     * Returns a Pair of (isValid, errorMessage)
     */
    fun validatePassword(password: String): Pair<Boolean, String?> {
        if (password.length < 8) {
            return Pair(false, "Password must be at least 8 characters long")
        }
        
        if (!password.any { it.isUpperCase() }) {
            return Pair(false, "Password must contain at least one uppercase letter")
        }
        
        if (!password.any { it.isLowerCase() }) {
            return Pair(false, "Password must contain at least one lowercase letter")
        }
        
        if (!password.any { it.isDigit() }) {
            return Pair(false, "Password must contain at least one digit")
        }
        
        return Pair(true, null)
    }

    /**
     * Sanitize user input to prevent injection attacks
     */
    fun sanitizeInput(input: String): String {
        return input
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
            .trim()
    }

    /**
     * Mask sensitive data for logging
     */
    fun maskSensitiveData(data: String, visibleChars: Int = 4): String {
        if (data.length <= visibleChars) {
            return "*".repeat(data.length)
        }
        return "*".repeat(data.length - visibleChars) + data.takeLast(visibleChars)
    }
}
