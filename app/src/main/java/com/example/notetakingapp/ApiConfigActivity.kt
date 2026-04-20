package com.example.notetakingapp

import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.notetakingapp.databinding.ActivityApiConfigBinding
import com.example.notetakingapp.util.PreferencesManager
import kotlinx.coroutines.launch

/**
 * Activity for configuring all API credentials (Google Drive, AI providers)
 */
class ApiConfigActivity : AppCompatActivity() {

    private lateinit var binding: ActivityApiConfigBinding
    private lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApiConfigBinding.inflate(layoutInflater)
        setContentView(binding.root)

        preferencesManager = PreferencesManager.getInstance(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.api_configuration)
        }

        setupViews()
        loadCurrentSettings()
    }

    private fun setupViews() {
        binding.saveButton.setOnClickListener {
            saveAllSettings()
        }

        binding.clearAllButton.setOnClickListener {
            clearAllSettings()
        }

        // Test connection buttons
        binding.testGeminiButton.setOnClickListener {
            testConnection("gemini")
        }

        binding.testOpenaiButton.setOnClickListener {
            testConnection("openai")
        }

        binding.testQwenButton.setOnClickListener {
            testConnection("qwen")
        }

        binding.testDeepseekButton.setOnClickListener {
            testConnection("deepseek")
        }

        binding.testGoogleDriveButton.setOnClickListener {
            testConnection("google_drive")
        }
    }

    private fun loadCurrentSettings() {
        lifecycleScope.launch {
            // Google Drive
            val driveClientId = preferencesManager.getGoogleDriveClientId()
            val driveApiKey = preferencesManager.getGoogleDriveApiKey()
            val driveApiSecret = preferencesManager.getGoogleDriveApiSecret()
            binding.googleDriveClientIdEdit.setText(driveClientId)
            binding.googleDriveApiKeyEdit.setText(driveApiKey)
            binding.googleDriveApiSecretEdit.setText(driveApiSecret)

            // AI Providers
            val geminiKey = preferencesManager.getGeminiApiKey()
            val openaiKey = preferencesManager.getOpenaiApiKey()
            val qwenKey = preferencesManager.getQwenApiKey()
            val deepseekKey = preferencesManager.getDeepseekApiKey()

            binding.geminiApiKeyEdit.setText(geminiKey)
            binding.openaiApiKeyEdit.setText(openaiKey)
            binding.qwenApiKeyEdit.setText(qwenKey)
            binding.deepseekApiKeyEdit.setText(deepseekKey)

            updateStatusIndicators(geminiKey, openaiKey, qwenKey, deepseekKey, driveApiKey)
        }
    }

    private fun updateStatusIndicators(
        gemini: String,
        openai: String,
        qwen: String,
        deepseek: String,
        driveKey: String
    ) {
        binding.geminiStatus.text = if (gemini.isNotEmpty()) "✓ Configured" else "✗ Not configured"
        binding.openaiStatus.text = if (openai.isNotEmpty()) "✓ Configured" else "✗ Not configured"
        binding.qwenStatus.text = if (qwen.isNotEmpty()) "✓ Configured" else "✗ Not configured"
        binding.deepseekStatus.text = if (deepseek.isNotEmpty()) "✓ Configured" else "✗ Not configured"
        binding.googleDriveStatus.text = if (driveKey.isNotEmpty()) "✓ Configured" else "✗ Not configured"
    }

    private fun saveAllSettings() {
        val googleDriveClientId = binding.googleDriveClientIdEdit.text?.toString()?.trim() ?: ""
        val googleDriveApiKey = binding.googleDriveApiKeyEdit.text?.toString()?.trim() ?: ""
        val googleDriveApiSecret = binding.googleDriveApiSecretEdit.text?.toString()?.trim() ?: ""

        val geminiKey = binding.geminiApiKeyEdit.text?.toString()?.trim() ?: ""
        val openaiKey = binding.openaiApiKeyEdit.text?.toString()?.trim() ?: ""
        val qwenKey = binding.qwenApiKeyEdit.text?.toString()?.trim() ?: ""
        val deepseekKey = binding.deepseekApiKeyEdit.text?.toString()?.trim() ?: ""

        lifecycleScope.launch {
            preferencesManager.updateGoogleDriveClientId(googleDriveClientId)
            preferencesManager.updateGoogleDriveApiKey(googleDriveApiKey)
            preferencesManager.updateGoogleDriveApiSecret(googleDriveApiSecret)

            preferencesManager.updateGeminiApiKey(geminiKey)
            preferencesManager.updateOpenaiApiKey(openaiKey)
            preferencesManager.updateQwenApiKey(qwenKey)
            preferencesManager.updateDeepseekApiKey(deepseekKey)

            Toast.makeText(this@ApiConfigActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
            updateStatusIndicators(geminiKey, openaiKey, qwenKey, deepseekKey, googleDriveApiKey)
        }
    }

    private fun clearAllSettings() {
        lifecycleScope.launch {
            preferencesManager.updateGoogleDriveClientId("")
            preferencesManager.updateGoogleDriveApiKey("")
            preferencesManager.updateGoogleDriveApiSecret("")
            preferencesManager.updateGoogleDriveAccessToken("")

            preferencesManager.updateGeminiApiKey("")
            preferencesManager.updateOpenaiApiKey("")
            preferencesManager.updateQwenApiKey("")
            preferencesManager.updateDeepseekApiKey("")

            binding.googleDriveClientIdEdit.text?.clear()
            binding.googleDriveApiKeyEdit.text?.clear()
            binding.googleDriveApiSecretEdit.text?.clear()
            binding.geminiApiKeyEdit.text?.clear()
            binding.openaiApiKeyEdit.text?.clear()
            binding.qwenApiKeyEdit.text?.clear()
            binding.deepseekApiKeyEdit.text?.clear()

            updateStatusIndicators("", "", "", "", "")
            Toast.makeText(this@ApiConfigActivity, R.string.api_key_cleared, Toast.LENGTH_SHORT).show()
        }
    }

    private fun testConnection(provider: String) {
        lifecycleScope.launch {
            val apiKey = when (provider) {
                "gemini" -> preferencesManager.getGeminiApiKey()
                "openai" -> preferencesManager.getOpenaiApiKey()
                "qwen" -> preferencesManager.getQwenApiKey()
                "deepseek" -> preferencesManager.getDeepseekApiKey()
                "google_drive" -> preferencesManager.getGoogleDriveApiKey()
                else -> ""
            }

            if (apiKey.isEmpty()) {
                Toast.makeText(this@ApiConfigActivity, "API key not configured", Toast.LENGTH_SHORT).show()
                return@launch
            }

            // Show loading state
            Toast.makeText(this@ApiConfigActivity, "Testing $provider connection...", Toast.LENGTH_SHORT).show()

            // Test AI provider connections
            val success = if (provider != "google_drive") {
                try {
                    val aiServiceHelper = com.example.notetakingapp.util.AIServiceHelper.getInstance(this@ApiConfigActivity)
                    aiServiceHelper.testConnection(provider)
                } catch (e: Exception) {
                    false
                }
            } else {
                // For Google Drive, just check if credentials are present
                val clientId = preferencesManager.getGoogleDriveClientId()
                val apiSecret = preferencesManager.getGoogleDriveApiSecret()
                clientId.isNotEmpty() && apiKey.isNotEmpty() && apiSecret.isNotEmpty()
            }

            if (success) {
                Toast.makeText(this@ApiConfigActivity, "$provider connection successful!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this@ApiConfigActivity, "$provider connection failed. Check your API key and internet connection.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
