package com.example.notetakingapp

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notetakingapp.databinding.ActivitySettingsBinding
import com.example.notetakingapp.ui.viewmodel.MainViewModel
import com.example.notetakingapp.util.PreferencesManager
import kotlinx.coroutines.launch

/**
 * Settings Activity - Main settings screen with categorized options
 */
class SettingsActivity : BaseActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settingsAdapter: SettingsAdapter
    private val viewModel: MainViewModel by viewModels()
    private var isRecreating = false // Flag to prevent infinite recreation loops

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.settings)
        }

        setupRecyclerView()
        loadSettings()
    }

    override fun onResume() {
        super.onResume()
        // Reset the recreation flag after activity resumes
        isRecreating = false
    }
    
    override fun recreate() {
        if (!isRecreating) {
            isRecreating = true
            super.recreate()
        }
    }

    private fun setupRecyclerView() {
        settingsAdapter = SettingsAdapter(
            onItemClick = { settingItem ->
                handleSettingClick(settingItem)
            }
        )

        binding.settingsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@SettingsActivity)
            adapter = settingsAdapter
        }
    }

    private fun loadSettings() {
        lifecycleScope.launch {
            // Load current toggle states from preferences
            val markdownPreviewEnabled = preferencesManager.getEnableMarkdownPreview()
            val autoBackupEnabled = preferencesManager.getAutoBackupEnabled()
            val aiAutoTagging = preferencesManager.getAIAutoTagging()
            val aiSummaryEnabled = preferencesManager.getAISummaryEnabled()
            val encryptionEnabled = preferencesManager.getEncryptionEnabled()
            val biometricAuthEnabled = preferencesManager.getBiometricAuthEnabled()
            val hidePrivateNotes = preferencesManager.getHidePrivateNotes()
            val reminderNotificationsEnabled = preferencesManager.getReminderNotificationsEnabled()
            val detectDuplicates = preferencesManager.getDetectDuplicates()
            val searchHistoryEnabled = preferencesManager.getSearchHistoryEnabled()
            val ocrEnabled = preferencesManager.getOCREnabled()
            val voiceToTextEnabled = preferencesManager.getVoiceToTextEnabled()
            val spellCheckEnabled = preferencesManager.getSpellCheckEnabled()
            val notificationVibration = preferencesManager.getNotificationVibration()

            // Load current theme and color scheme values
            val currentThemeMode = preferencesManager.getThemeMode()
            val currentColorScheme = preferencesManager.getColorSchemeValue()
            val currentFontSizeScale = preferencesManager.getFontSizeScale()
            val currentViewMode = preferencesManager.getViewMode()
            val currentSortOrder = preferencesManager.getSortOrder()
            val currentAiProvider = preferencesManager.getAiProvider()
            val currentBackupFrequency = preferencesManager.getBackupFrequency()
            val currentExportFormat = preferencesManager.getExportFormat()

            // Get display strings for current values
            val themeSubtitle = when (currentThemeMode) {
                "system" -> getString(R.string.theme_system)
                "light" -> getString(R.string.theme_light)
                "dark" -> getString(R.string.theme_dark)
                else -> getString(R.string.theme_system)
            }

            val colorSubtitle = when (currentColorScheme) {
                "blue" -> getString(R.string.color_blue)
                "green" -> getString(R.string.color_green)
                "purple" -> getString(R.string.color_purple)
                "orange" -> getString(R.string.color_orange)
                "red" -> getString(R.string.color_red)
                "teal" -> getString(R.string.color_teal)
                else -> getString(R.string.color_blue)
            }

            val fontSizeSubtitle = when {
                currentFontSizeScale <= 0.9f -> getString(R.string.font_size_small)
                currentFontSizeScale >= 1.1f -> getString(R.string.font_size_large)
                else -> getString(R.string.font_size_normal)
            }

            val viewModeSubtitle = when (currentViewMode) {
                "grid" -> getString(R.string.view_grid)
                else -> getString(R.string.view_list)
            }

            val sortOrderSubtitle = when (currentSortOrder) {
                "title" -> getString(R.string.sort_by_title)
                "created" -> getString(R.string.sort_by_created)
                "category" -> getString(R.string.sort_by_category)
                else -> getString(R.string.sort_by_updated)
            }

            val aiProviderSubtitle = when (currentAiProvider) {
                "openai" -> getString(R.string.ai_chatgpt)
                "qwen" -> getString(R.string.ai_qwen)
                "deepseek" -> getString(R.string.ai_deepseek)
                else -> getString(R.string.ai_gemini)
            }

            val backupFrequencySubtitle = when (currentBackupFrequency) {
                "daily" -> getString(R.string.backup_daily)
                "monthly" -> getString(R.string.backup_monthly)
                else -> getString(R.string.backup_weekly)
            }

            val exportFormatSubtitle = when (currentExportFormat) {
                "json" -> getString(R.string.format_json)
                "pdf" -> getString(R.string.format_pdf)
                "txt" -> getString(R.string.format_txt)
                "html" -> getString(R.string.format_html)
                "markdown" -> getString(R.string.format_markdown)
                else -> getString(R.string.format_json)
            }

            val currentMaxVersions = preferencesManager.getMaxVersionHistory()
            val versionHistorySubtitle = if (currentMaxVersions >= 999) {
                getString(R.string.unlimited)
            } else {
                currentMaxVersions.toString()
            }

            val settingsSections = listOf(
                SettingsSection(
                    title = getString(R.string.settings_appearance),
                    icon = android.R.drawable.ic_menu_gallery,
                    items = listOf(
                        SettingItem(
                            id = "theme",
                            title = getString(R.string.theme_mode),
                            subtitle = themeSubtitle,
                            icon = android.R.drawable.ic_menu_day
                        ),
                        SettingItem(
                            id = "color_scheme",
                            title = getString(R.string.color_scheme),
                            subtitle = colorSubtitle,
                            icon = android.R.drawable.ic_menu_gallery
                        ),
                        SettingItem(
                            id = "font_size",
                            title = getString(R.string.font_size),
                            subtitle = fontSizeSubtitle,
                            icon = android.R.drawable.ic_menu_edit
                        ),
                        SettingItem(
                            id = "view_mode",
                            title = getString(R.string.view_mode),
                            subtitle = viewModeSubtitle,
                            icon = android.R.drawable.ic_menu_view
                        ),
                        SettingItem(
                            id = "sort_order",
                            title = getString(R.string.sort_order),
                            subtitle = sortOrderSubtitle,
                            icon = android.R.drawable.ic_menu_sort_by_size
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_editor),
                    icon = android.R.drawable.ic_menu_edit,
                    items = listOf(
                        SettingItem(
                            id = "markdown_preview",
                            title = getString(R.string.enable_markdown_preview),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_edit,
                            isToggle = true,
                            isChecked = markdownPreviewEnabled
                        ),
                        SettingItem(
                            id = "spell_check",
                            title = getString(R.string.spell_check),
                            subtitle = "",
                            icon = android.R.drawable.ic_input_add,
                            isToggle = true,
                            isChecked = spellCheckEnabled
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_backup_sync),
                    icon = android.R.drawable.ic_menu_save,
                    items = listOf(
                        SettingItem(
                            id = "google_drive_setup",
                            title = getString(R.string.google_drive_setup),
                            subtitle = getString(R.string.configure),
                            icon = android.R.drawable.ic_menu_upload
                        ),
                        SettingItem(
                            id = "google_drive_config",
                            title = getString(R.string.google_drive_config),
                            subtitle = getString(R.string.configure_api_credentials),
                            icon = android.R.drawable.ic_menu_manage
                        ),
                        SettingItem(
                            id = "auto_backup",
                            title = getString(R.string.auto_backup),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_recent_history,
                            isToggle = true,
                            isChecked = autoBackupEnabled
                        ),
                        SettingItem(
                            id = "backup_frequency",
                            title = getString(R.string.backup_frequency),
                            subtitle = backupFrequencySubtitle,
                            icon = android.R.drawable.ic_menu_recent_history
                        ),
                        SettingItem(
                            id = "export_format",
                            title = getString(R.string.export_format),
                            subtitle = exportFormatSubtitle,
                            icon = android.R.drawable.ic_menu_share
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_ai_integration),
                    icon = android.R.drawable.ic_menu_info_details,
                    items = listOf(
                        SettingItem(
                            id = "ai_config",
                            title = getString(R.string.ai_api_configuration),
                            subtitle = getString(R.string.configure_ai_apis),
                            icon = android.R.drawable.ic_menu_manage
                        ),
                        SettingItem(
                            id = "ai_provider",
                            title = getString(R.string.ai_provider),
                            subtitle = aiProviderSubtitle,
                            icon = android.R.drawable.ic_menu_info_details
                        ),
                        SettingItem(
                            id = "ai_auto_tagging",
                            title = getString(R.string.ai_auto_tagging),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_share,
                            isToggle = true,
                            isChecked = aiAutoTagging
                        ),
                        SettingItem(
                            id = "ai_summary",
                            title = getString(R.string.ai_summary),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_agenda,
                            isToggle = true,
                            isChecked = aiSummaryEnabled
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_security),
                    icon = android.R.drawable.ic_lock_lock,
                    items = listOf(
                        SettingItem(
                            id = "encryption",
                            title = getString(R.string.enable_encryption),
                            subtitle = "",
                            icon = android.R.drawable.ic_lock_lock,
                            isToggle = true,
                            isChecked = encryptionEnabled
                        ),
                        SettingItem(
                            id = "biometric_auth",
                            title = getString(R.string.biometric_auth),
                            subtitle = "",
                            icon = android.R.drawable.ic_lock_lock,
                            isToggle = true,
                            isChecked = biometricAuthEnabled
                        ),
                        SettingItem(
                            id = "hide_private_notes",
                            title = getString(R.string.hide_private_notes),
                            subtitle = "",
                            icon = R.drawable.ic_note,
                            isToggle = true,
                            isChecked = hidePrivateNotes
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_notifications),
                    icon = android.R.drawable.ic_dialog_info,
                    items = listOf(
                        SettingItem(
                            id = "reminder_notifications",
                            title = getString(R.string.reminder_notifications),
                            subtitle = "",
                            icon = android.R.drawable.ic_dialog_info,
                            isToggle = true,
                            isChecked = reminderNotificationsEnabled
                        ),
                        SettingItem(
                            id = "vibration",
                            title = getString(R.string.vibration),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_manage,
                            isToggle = true,
                            isChecked = notificationVibration
                        )
                    )
                ),
                SettingsSection(
                    title = getString(R.string.settings_advanced),
                    icon = android.R.drawable.ic_menu_manage,
                    items = listOf(
                        SettingItem(
                            id = "version_history",
                            title = getString(R.string.version_history),
                            subtitle = versionHistorySubtitle,
                            icon = android.R.drawable.ic_menu_recent_history
                        ),
                        SettingItem(
                            id = "detect_duplicates",
                            title = getString(R.string.detect_duplicates),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_search,
                            isToggle = true,
                            isChecked = detectDuplicates
                        ),
                        SettingItem(
                            id = "search_history",
                            title = getString(R.string.search_history),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_recent_history,
                            isToggle = true,
                            isChecked = searchHistoryEnabled
                        ),
                        SettingItem(
                            id = "ocr",
                            title = getString(R.string.ocr),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_camera,
                            isToggle = true,
                            isChecked = ocrEnabled
                        ),
                        SettingItem(
                            id = "voice_to_text",
                            title = getString(R.string.voice_to_text),
                            subtitle = "",
                            icon = android.R.drawable.ic_btn_speak_now,
                            isToggle = true,
                            isChecked = voiceToTextEnabled
                        ),
                        SettingItem(
                            id = "clear_search_history",
                            title = getString(R.string.clear_search_history),
                            subtitle = "",
                            icon = android.R.drawable.ic_menu_delete
                        )
                    )
                )
            )

            settingsAdapter.submitList(settingsSections)
        }
    }

    private fun handleSettingClick(item: SettingItem) {
        when (item.id) {
            "theme" -> showThemeDialog()
            "color_scheme" -> showColorSchemeDialog()
            "font_size" -> showFontSizeDialog()
            "view_mode" -> showViewModeDialog()
            "sort_order" -> showSortOrderDialog()
            "google_drive_setup" -> startActivity(Intent(this, GoogleDriveSetupActivity::class.java))
            "google_drive_config" -> startActivity(Intent(this, ApiConfigActivity::class.java))
            "ai_config" -> startActivity(Intent(this, ApiConfigActivity::class.java))
            "ai_provider" -> showAiProviderDialog()
            "backup_frequency" -> showBackupFrequencyDialog()
            "export_format" -> showExportFormatDialog()
            "version_history" -> showMaxVersionsDialog()
            "clear_search_history" -> confirmClearSearchHistory()
            else -> {
                // Handle toggle switches
                if (item.isToggle) {
                    toggleSetting(item.id)
                }
            }
        }
    }

    private fun showThemeDialog() {
        val themes = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        val themeValues = arrayOf("system", "light", "dark")

        lifecycleScope.launch {
            val currentThemeMode = preferencesManager.getThemeMode()
            val selectedIndex = when (currentThemeMode) {
                "system" -> 0
                "light" -> 1
                "dark" -> 2
                else -> 0
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.theme_mode)
                .setSingleChoiceItems(themes, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        val newTheme = themeValues[which]
                        preferencesManager.updateThemeMode(newTheme)
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                        // Recreate activity to apply theme change immediately
                        if (!isRecreating) {
                            isRecreating = true
                            recreate()
                        }
                    }
                }
                .show()
        }
    }

    private fun showColorSchemeDialog() {
        val colors = arrayOf(getString(R.string.color_blue), getString(R.string.color_green), getString(R.string.color_purple), getString(R.string.color_orange), getString(R.string.color_red), getString(R.string.color_teal))
        val colorValues = arrayOf("blue", "green", "purple", "orange", "red", "teal")

        lifecycleScope.launch {
            val currentColorScheme = preferencesManager.getColorSchemeValue()
            val selectedIndex = when (currentColorScheme) {
                "blue" -> 0
                "green" -> 1
                "purple" -> 2
                "orange" -> 3
                "red" -> 4
                "teal" -> 5
                else -> 0
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.color_scheme)
                .setSingleChoiceItems(colors, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateColorScheme(colorValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                        // Recreate activity to apply color scheme change immediately
                        if (!isRecreating) {
                            isRecreating = true
                            recreate()
                        }
                    }
                }
                .show()
        }
    }

    private fun showFontSizeDialog() {
        val sizes = arrayOf(
            getString(R.string.font_size_small),
            getString(R.string.font_size_normal),
            getString(R.string.font_size_large)
        )
        val sizeValues = arrayOf(0.85f, 1.0f, 1.15f)

        lifecycleScope.launch {
            val currentFontSizeScale = preferencesManager.getFontSizeScale()
            val selectedIndex = when {
                currentFontSizeScale <= 0.9f -> 0
                currentFontSizeScale >= 1.1f -> 2
                else -> 1
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.font_size)
                .setSingleChoiceItems(sizes, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateFontSizeScale(sizeValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                        // Recreate activity to apply font size change immediately
                        if (!isRecreating) {
                            isRecreating = true
                            recreate()
                        }
                    }
                }
                .show()
        }
    }

    private fun showViewModeDialog() {
        val modes = arrayOf(
            getString(R.string.view_list),
            getString(R.string.view_grid)
        )
        val modeValues = arrayOf("list", "grid")

        lifecycleScope.launch {
            val currentViewMode = preferencesManager.getViewMode()
            val selectedIndex = if (currentViewMode == "grid") 1 else 0

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.view_mode)
                .setSingleChoiceItems(modes, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateViewMode(modeValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                        // Recreate activity to apply view mode change immediately
                        if (!isRecreating) {
                            isRecreating = true
                            recreate()
                        }
                    }
                }
                .show()
        }
    }

    private fun showSortOrderDialog() {
        val orders = arrayOf(
            getString(R.string.sort_by_updated),
            getString(R.string.sort_by_title),
            getString(R.string.sort_by_created),
            getString(R.string.sort_by_category)
        )
        val orderValues = arrayOf("updated", "title", "created", "category")

        lifecycleScope.launch {
            val currentSortOrder = preferencesManager.getSortOrder()
            val selectedIndex = when (currentSortOrder) {
                "updated" -> 0
                "title" -> 1
                "created" -> 2
                "category" -> 3
                else -> 0
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.sort_order)
                .setSingleChoiceItems(orders, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateSortOrder(orderValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                        // Recreate activity to apply sort order change immediately
                        if (!isRecreating) {
                            isRecreating = true
                            recreate()
                        }
                    }
                }
                .show()
        }
    }

    private fun showAiProviderDialog() {
        val providers = arrayOf(
            getString(R.string.ai_gemini),
            getString(R.string.ai_chatgpt),
            getString(R.string.ai_qwen),
            getString(R.string.ai_deepseek)
        )
        val providerValues = arrayOf("gemini", "openai", "qwen", "deepseek")

        lifecycleScope.launch {
            val currentAiProvider = preferencesManager.getAiProvider()
            val selectedIndex = when (currentAiProvider) {
                "gemini" -> 0
                "openai" -> 1
                "qwen" -> 2
                "deepseek" -> 3
                else -> 0
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.ai_provider)
                .setSingleChoiceItems(providers, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateAiProvider(providerValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitles
                        dialog.dismiss()
                    }
                }
                .show()
        }
    }

    private fun showApiKeyDialog(providerName: String, providerKey: String) {
        val editText = android.widget.EditText(this)
        editText.hint = getString(R.string.enter_api_key)
        editText.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("$providerName ${getString(R.string.api_key)}")
            .setView(editText)
            .setPositiveButton(R.string.save) { _, _ ->
                val apiKey = editText.text.toString().trim()
                if (apiKey.isNotEmpty()) {
                    lifecycleScope.launch {
                        when (providerKey) {
                            "gemini" -> preferencesManager.updateGeminiApiKey(apiKey)
                            "openai" -> preferencesManager.updateOpenaiApiKey(apiKey)
                            "qwen" -> preferencesManager.updateQwenApiKey(apiKey)
                            "deepseek" -> preferencesManager.updateDeepseekApiKey(apiKey)
                        }
                        Toast.makeText(this@SettingsActivity, R.string.api_key_saved, Toast.LENGTH_SHORT).show()
                        loadSettings()
                    }
                }
            }
            .setNeutralButton(R.string.clear) { _, _ ->
                lifecycleScope.launch {
                    when (providerKey) {
                        "gemini" -> preferencesManager.updateGeminiApiKey("")
                        "openai" -> preferencesManager.updateOpenaiApiKey("")
                        "qwen" -> preferencesManager.updateQwenApiKey("")
                        "deepseek" -> preferencesManager.updateDeepseekApiKey("")
                    }
                    Toast.makeText(this@SettingsActivity, R.string.api_key_cleared, Toast.LENGTH_SHORT).show()
                    loadSettings()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showBackupFrequencyDialog() {
        val frequencies = arrayOf(
            getString(R.string.backup_daily),
            getString(R.string.backup_weekly),
            getString(R.string.backup_monthly)
        )
        val frequencyValues = arrayOf("daily", "weekly", "monthly")

        lifecycleScope.launch {
            val currentBackupFrequency = preferencesManager.getBackupFrequency()
            val selectedIndex = when (currentBackupFrequency) {
                "daily" -> 0
                "weekly" -> 1
                "monthly" -> 2
                else -> 1
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.backup_frequency)
                .setSingleChoiceItems(frequencies, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateBackupFrequency(frequencyValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings()
                        dialog.dismiss()
                    }
                }
                .show()
        }
    }

    private fun showExportFormatDialog() {
        val formats = arrayOf(
            getString(R.string.format_json),
            getString(R.string.format_pdf),
            getString(R.string.format_txt),
            getString(R.string.format_html),
            getString(R.string.format_markdown)
        )
        val formatValues = arrayOf("json", "pdf", "txt", "html", "markdown")

        lifecycleScope.launch {
            // Get current export format to show selected item
            val currentExportFormat = preferencesManager.getExportFormat()
            val selectedIndex = when (currentExportFormat) {
                "json" -> 0
                "pdf" -> 1
                "txt" -> 2
                "html" -> 3
                "markdown" -> 4
                else -> 0
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.export_format)
                .setSingleChoiceItems(formats, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateExportFormat(formatValues[which])
                        Toast.makeText(this@SettingsActivity, "${getString(R.string.export_format)}: ${formats[which]}", Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                    }
                }
                .show()
        }
    }

    private fun showMaxVersionsDialog() {
        val versions = arrayOf("10", "25", "50", "100", getString(R.string.unlimited))
        val versionValues = arrayOf(10, 25, 50, 100, 999)

        lifecycleScope.launch {
            val currentMaxVersions = preferencesManager.getMaxVersionHistory()
            val selectedIndex = when (currentMaxVersions) {
                10 -> 0
                25 -> 1
                50 -> 2
                100 -> 3
                else -> 4 // 999 or unlimited
            }

            AlertDialog.Builder(this@SettingsActivity)
                .setTitle(R.string.max_versions)
                .setSingleChoiceItems(versions, selectedIndex) { dialog, which ->
                    lifecycleScope.launch {
                        preferencesManager.updateMaxVersionHistory(versionValues[which])
                        Toast.makeText(this@SettingsActivity, R.string.setting_updated, Toast.LENGTH_SHORT).show()
                        loadSettings() // Reload to update subtitle
                        dialog.dismiss()
                    }
                }
                .show()
        }
    }

    private fun toggleSetting(settingId: String) {
        lifecycleScope.launch {
            when (settingId) {
                "markdown_preview" -> {
                    val current = preferencesManager.getEnableMarkdownPreview()
                    preferencesManager.updateEnableMarkdownPreview(!current)
                }
                "spell_check" -> {
                    val current = preferencesManager.getSpellCheckEnabled()
                    preferencesManager.updateSpellCheckEnabled(!current)
                }
                "auto_backup" -> {
                    val current = preferencesManager.getAutoBackupEnabled()
                    preferencesManager.updateAutoBackupEnabled(!current)
                    
                    // Schedule or cancel auto-backup based on new setting
                    val backupScheduler = com.example.notetakingapp.util.BackupScheduler.getInstance(this@SettingsActivity)
                    if (!current) {
                        backupScheduler.scheduleAutoBackup()
                        Toast.makeText(this@SettingsActivity, R.string.auto_backup_enabled, Toast.LENGTH_SHORT).show()
                    } else {
                        backupScheduler.cancelAutoBackup()
                        Toast.makeText(this@SettingsActivity, R.string.auto_backup_disabled, Toast.LENGTH_SHORT).show()
                    }
                }
                "ai_auto_tagging" -> {
                    val current = preferencesManager.getAIAutoTagging()
                    preferencesManager.updateAIAutoTagging(!current)
                }
                "ai_summary" -> {
                    val current = preferencesManager.getAISummaryEnabled()
                    preferencesManager.updateAISummaryEnabled(!current)
                }
                "encryption" -> {
                    val current = preferencesManager.getEncryptionEnabled()
                    preferencesManager.updateEncryptionEnabled(!current)
                }
                "biometric_auth" -> {
                    val current = preferencesManager.getBiometricAuthEnabled()
                    preferencesManager.updateBiometricAuthEnabled(!current)
                }
                "hide_private_notes" -> {
                    val current = preferencesManager.getHidePrivateNotes()
                    preferencesManager.updateHidePrivateNotes(!current)
                }
                "reminder_notifications" -> {
                    val current = preferencesManager.getReminderNotificationsEnabled()
                    preferencesManager.updateReminderNotificationsEnabled(!current)
                }
                "vibration" -> {
                    val current = preferencesManager.getNotificationVibration()
                    preferencesManager.updateNotificationVibration(!current)
                }
                "detect_duplicates" -> {
                    val current = preferencesManager.getDetectDuplicates()
                    preferencesManager.updateDetectDuplicates(!current)
                }
                "search_history" -> {
                    val current = preferencesManager.getSearchHistoryEnabled()
                    preferencesManager.updateSearchHistoryEnabled(!current)
                }
                "ocr" -> {
                    val current = preferencesManager.getOCREnabled()
                    preferencesManager.updateOCREnabled(!current)
                }
                "voice_to_text" -> {
                    val current = preferencesManager.getVoiceToTextEnabled()
                    preferencesManager.updateVoiceToTextEnabled(!current)
                }
            }
            loadSettings()
        }
    }

    private fun confirmClearSearchHistory() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_search_history)
            .setMessage(R.string.are_you_sure)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch {
                    viewModel.clearAllSearchHistory()
                    Toast.makeText(this@SettingsActivity, R.string.search_history_cleared, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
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

// Data classes for settings
data class SettingsSection(
    val title: String,
    val icon: Int,
    val items: List<SettingItem>
)

data class SettingItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: Int,
    val isToggle: Boolean = false,
    var isChecked: Boolean = false
)
