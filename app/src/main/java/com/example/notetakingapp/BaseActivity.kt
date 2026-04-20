package com.example.notetakingapp

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.notetakingapp.util.PreferencesManager
import com.google.android.material.color.DynamicColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Base Activity that applies theme and color scheme to all activities
 */
abstract class BaseActivity : AppCompatActivity() {

    protected open val preferencesManager: PreferencesManager by lazy { PreferencesManager.getInstance(this) }
    private var fontSizeScale: Float = 1.0f

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply dynamic colors if available (Material You)
        DynamicColors.applyToActivityIfAvailable(this)

        super.onCreate(savedInstanceState)

        // Load font size scale (will be applied after setContentView by subclasses)
        loadFontSizeScaleAsync()
    }

    override fun onResume() {
        super.onResume()
        // Re-apply font size when returning to activity (in case it was changed in settings)
        applyFontSizeToRootView()
    }

    /**
     * Loads the font size scale from preferences asynchronously
     */
    private fun loadFontSizeScaleAsync() {
        CoroutineScope(Dispatchers.Main).launch {
            fontSizeScale = preferencesManager.getFontSizeScale()
            // Apply immediately if content view is already set
            applyFontSizeToRootView()
        }
    }

    /**
     * Applies font size scale to the root view and all its children
     */
    private fun applyFontSizeToRootView() {
        val rootView = window.decorView.findViewById<View>(android.R.id.content)
        rootView?.let {
            applyFontSizeToView(it, fontSizeScale)
        }
    }

    /**
     * Applies font size scale to all text views in the view hierarchy
     */
    protected fun applyFontSizeToView(view: View, scale: Float) {
        if (view is TextView) {
            // Store original text size in tag to avoid cumulative scaling
            val originalSize = if (view.getTag(R.id.original_text_size_tag) != null) {
                view.getTag(R.id.original_text_size_tag) as Float
            } else {
                view.textSize
            }
            
            // Save original size if not already saved
            if (view.getTag(R.id.original_text_size_tag) == null) {
                view.setTag(R.id.original_text_size_tag, originalSize)
            }
            
            // Apply scale to original size
            view.textSize = originalSize * scale
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyFontSizeToView(view.getChildAt(i), scale)
            }
        }
    }

    /**
     * Refreshes the activity with current theme settings
     */
    fun refreshTheme() {
        // Only recreate if not already in the process of recreating
        // This flag is managed by each subclass
        recreate()
    }
}
