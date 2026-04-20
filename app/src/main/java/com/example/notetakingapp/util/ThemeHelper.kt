package com.example.notetakingapp.util

import android.content.Context
import android.graphics.Color
import androidx.core.content.ContextCompat
import com.example.notetakingapp.R
import com.google.android.material.color.DynamicColors

/**
 * Helper class to manage dynamic color schemes
 */
object ThemeHelper {

    /**
     * Returns the color palette for the given scheme
     */
    fun getColorPalette(context: Context, colorScheme: String): Map<String, Int> {
        return when (colorScheme) {
            "blue" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.blue_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.blue_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.blue_accent)
            )
            "green" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.green_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.green_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.green_accent)
            )
            "purple" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.purple_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.purple_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.purple_accent)
            )
            "orange" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.orange_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.orange_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.orange_accent)
            )
            "red" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.red_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.red_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.red_accent)
            )
            "teal" -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.teal_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.teal_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.teal_accent)
            )
            else -> mapOf(
                "primary" to ContextCompat.getColor(context, R.color.blue_primary),
                "primaryDark" to ContextCompat.getColor(context, R.color.blue_primary_dark),
                "accent" to ContextCompat.getColor(context, R.color.blue_accent)
            )
        }
    }

    /**
     * Checks if Dynamic Colors are available and supported
     */
    fun isDynamicColorAvailable(): Boolean {
        return DynamicColors.isDynamicColorAvailable()
    }
}
