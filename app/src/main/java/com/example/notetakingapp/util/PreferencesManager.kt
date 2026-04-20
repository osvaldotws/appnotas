package com.example.notetakingapp.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Extension property to create DataStore instance
private val Context.dataStore by preferencesDataStore(name = "note_preferences")

/**
 * Manages application preferences using DataStore
 */
class PreferencesManager private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: PreferencesManager? = null

        fun getInstance(context: Context): PreferencesManager {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: PreferencesManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }

        // Preference keys - Theme & Appearance
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val FONT_SIZE_SCALE = floatPreferencesKey("font_size_scale")
        val NOTES_VIEW_MODE = stringPreferencesKey("notes_view_mode") // grid or list
        val SORT_ORDER = stringPreferencesKey("sort_order") // title, created, updated, category

        // Preference keys - Editor
        val DEFAULT_NOTE_TYPE = stringPreferencesKey("default_note_type")
        val AUTO_SAVE_INTERVAL = intPreferencesKey("auto_save_interval")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val ENABLE_MARKDOWN_PREVIEW = booleanPreferencesKey("enable_markdown_preview")
        val SPELL_CHECK_ENABLED = booleanPreferencesKey("spell_check_enabled")

        // Preference keys - Backup & Sync
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val BACKUP_FREQUENCY = stringPreferencesKey("backup_frequency") // daily, weekly, monthly
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
        val EXPORT_FORMAT = stringPreferencesKey("export_format") // json, pdf, txt, html, markdown
        val GOOGLE_DRIVE_CLIENT_ID = stringPreferencesKey("google_drive_client_id")
        val GOOGLE_DRIVE_API_KEY = stringPreferencesKey("google_drive_api_key")
        val GOOGLE_DRIVE_API_SECRET = stringPreferencesKey("google_drive_api_secret")
        val GOOGLE_DRIVE_ACCESS_TOKEN = stringPreferencesKey("google_drive_access_token")
        val GOOGLE_DRIVE_ACCOUNT_NAME = stringPreferencesKey("google_drive_account_name")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")

        // Preference keys - AI Integration
        val AI_PROVIDER = stringPreferencesKey("ai_provider") // gemini, chatgpt, qwen, deepseek
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val QWEN_API_KEY = stringPreferencesKey("qwen_api_key")
        val DEEPSEEK_API_KEY = stringPreferencesKey("deepseek_api_key")
        val AI_AUTO_TAGGING = booleanPreferencesKey("ai_auto_tagging")
        val AI_AUTO_CATEGORIZATION = booleanPreferencesKey("ai_auto_categorization")
        val AI_SUMMARY_ENABLED = booleanPreferencesKey("ai_summary_enabled")

        // Preference keys - Security
        val ENCRYPTION_ENABLED = booleanPreferencesKey("encryption_enabled")
        val BIOMETRIC_AUTH_ENABLED = booleanPreferencesKey("biometric_auth_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val HIDE_PRIVATE_NOTES = booleanPreferencesKey("hide_private_notes")

        // Preference keys - Notifications
        val REMINDER_NOTIFICATIONS_ENABLED = booleanPreferencesKey("reminder_notifications_enabled")
        val NOTIFICATION_SOUND = stringPreferencesKey("notification_sound")
        val NOTIFICATION_VIBRATION = booleanPreferencesKey("notification_vibration")

        // Preference keys - Display
        val SHOW_WORD_COUNT = booleanPreferencesKey("show_word_count")
        val SHOW_READING_TIME = booleanPreferencesKey("show_reading_time")
        val SHOW_CREATION_DATE = booleanPreferencesKey("show_creation_date")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_delete")
        val SHOW_UNDO_DELETE = booleanPreferencesKey("show_undo_delete")

        // Preference keys - Advanced
        val MAX_VERSION_HISTORY = intPreferencesKey("max_version_history")
        val ENABLE_SMART_FOLDERS = booleanPreferencesKey("enable_smart_folders")
        val DETECT_DUPLICATES = booleanPreferencesKey("detect_duplicates")
        val SEARCH_HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")
        val OCR_ENABLED = booleanPreferencesKey("ocr_enabled")
        val VOICE_TO_TEXT_ENABLED = booleanPreferencesKey("voice_to_text_enabled")

        // Default values
        const val DEFAULT_THEME = "system" // system, light, dark
        const val DEFAULT_COLOR_SCHEME = "blue"
        const val DEFAULT_FONT_SIZE_SCALE = 1.0f
        const val DEFAULT_VIEW_MODE = "list"
        const val DEFAULT_SORT_ORDER = "updated"
        const val DEFAULT_AI_PROVIDER = "gemini"
        const val DEFAULT_BACKUP_FREQUENCY = "weekly"
        const val DEFAULT_MAX_VERSION_HISTORY = 50
    }

    // Theme & Appearance flows
    val themeMode: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[THEME_MODE] ?: DEFAULT_THEME
        }

    val colorScheme: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[COLOR_SCHEME] ?: DEFAULT_COLOR_SCHEME
        }

    val fontSizeScale: Flow<Float> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[FONT_SIZE_SCALE] ?: DEFAULT_FONT_SIZE_SCALE
        }

    val notesViewMode: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[NOTES_VIEW_MODE] ?: DEFAULT_VIEW_MODE
        }

    val sortOrder: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[SORT_ORDER] ?: DEFAULT_SORT_ORDER
        }

    // AI Settings flows
    val aiProvider: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[AI_PROVIDER] ?: DEFAULT_AI_PROVIDER
        }

    val aiAutoTagging: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[AI_AUTO_TAGGING] ?: false
        }

    val aiSummaryEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[AI_SUMMARY_ENABLED] ?: false
        }

    val geminiApiKey: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[GEMINI_API_KEY] ?: ""
        }

    val openaiApiKey: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[OPENAI_API_KEY] ?: ""
        }

    val qwenApiKey: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[QWEN_API_KEY] ?: ""
        }

    val deepseekApiKey: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[DEEPSEEK_API_KEY] ?: ""
        }

    // Google Drive settings flows
    val googleDriveClientId: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[GOOGLE_DRIVE_CLIENT_ID] ?: ""
        }

    // Backup & Sync settings flows
    val autoBackupEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[AUTO_BACKUP_ENABLED] ?: false
        }

    val backupFrequency: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[BACKUP_FREQUENCY] ?: DEFAULT_BACKUP_FREQUENCY
        }

    val exportFormat: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[EXPORT_FORMAT] ?: "json"
        }

    // Editor settings flows
    val enableMarkdownPreview: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[ENABLE_MARKDOWN_PREVIEW] ?: true
        }

    // Security settings flows
    val encryptionEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[ENCRYPTION_ENABLED] ?: false
        }

    val biometricAuthEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[BIOMETRIC_AUTH_ENABLED] ?: false
        }

    val hidePrivateNotes: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[HIDE_PRIVATE_NOTES] ?: false
        }

    // Notification settings flows
    val reminderNotificationsEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[REMINDER_NOTIFICATIONS_ENABLED] ?: true
        }

    val notificationVibration: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[NOTIFICATION_VIBRATION] ?: true
        }

    // Advanced settings flows
    val detectDuplicates: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[DETECT_DUPLICATES] ?: true
        }

    val searchHistoryEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[SEARCH_HISTORY_ENABLED] ?: true
        }

    val ocrEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[OCR_ENABLED] ?: true
        }

    val voiceToTextEnabled: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[VOICE_TO_TEXT_ENABLED] ?: true
        }

    // Suspended functions for one-time reads
    suspend fun getThemeMode(): String = context.dataStore.data.map { it[THEME_MODE] ?: DEFAULT_THEME }.first()
    suspend fun getColorSchemeValue(): String = context.dataStore.data.map { it[COLOR_SCHEME] ?: DEFAULT_COLOR_SCHEME }.first()
    suspend fun getFontSizeScale(): Float = context.dataStore.data.map { it[FONT_SIZE_SCALE] ?: DEFAULT_FONT_SIZE_SCALE }.first()
    suspend fun getViewMode(): String = context.dataStore.data.map { it[NOTES_VIEW_MODE] ?: DEFAULT_VIEW_MODE }.first()
    suspend fun getSortOrder(): String = context.dataStore.data.map { it[SORT_ORDER] ?: DEFAULT_SORT_ORDER }.first()
    suspend fun getAiProvider(): String = context.dataStore.data.map { it[AI_PROVIDER] ?: DEFAULT_AI_PROVIDER }.first()
    suspend fun getBackupFrequency(): String = context.dataStore.data.map { it[BACKUP_FREQUENCY] ?: DEFAULT_BACKUP_FREQUENCY }.first()
    suspend fun getMaxVersionHistory(): Int = context.dataStore.data.map { it[MAX_VERSION_HISTORY] ?: DEFAULT_MAX_VERSION_HISTORY }.first()
    suspend fun getGeminiApiKey(): String = context.dataStore.data.map { it[GEMINI_API_KEY] ?: "" }.first()
    suspend fun getOpenaiApiKey(): String = context.dataStore.data.map { it[OPENAI_API_KEY] ?: "" }.first()
    suspend fun getQwenApiKey(): String = context.dataStore.data.map { it[QWEN_API_KEY] ?: "" }.first()
    suspend fun getDeepseekApiKey(): String = context.dataStore.data.map { it[DEEPSEEK_API_KEY] ?: "" }.first()
    suspend fun getGoogleDriveClientId(): String = context.dataStore.data.map { it[GOOGLE_DRIVE_CLIENT_ID] ?: "" }.first()

    // Update functions
    suspend fun updateThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
        }
        // Apply theme immediately using AppCompatDelegate
        applyThemeMode(mode)
    }

    /**
     * Applies the theme mode globally using AppCompatDelegate
     */
    private fun applyThemeMode(mode: String) {
        val nightMode = when (mode) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    suspend fun updateColorScheme(scheme: String) {
        context.dataStore.edit { preferences ->
            preferences[COLOR_SCHEME] = scheme
        }
    }

    suspend fun updateFontSizeScale(scale: Float) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SIZE_SCALE] = scale.coerceIn(0.7f, 1.5f)
        }
    }

    suspend fun updateViewMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[NOTES_VIEW_MODE] = mode
        }
    }

    suspend fun updateSortOrder(order: String) {
        context.dataStore.edit { preferences ->
            preferences[SORT_ORDER] = order
        }
    }

    suspend fun updateGeminiApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[GEMINI_API_KEY] = apiKey
        }
    }

    suspend fun updateOpenaiApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[OPENAI_API_KEY] = apiKey
        }
    }

    suspend fun updateQwenApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[QWEN_API_KEY] = apiKey
        }
    }

    suspend fun updateDeepseekApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[DEEPSEEK_API_KEY] = apiKey
        }
    }

    suspend fun updateAiProvider(provider: String) {
        context.dataStore.edit { preferences ->
            preferences[AI_PROVIDER] = provider
        }
    }

    suspend fun updateGoogleDriveClientId(clientId: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_DRIVE_CLIENT_ID] = clientId
        }
    }

    suspend fun updateGoogleDriveApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_DRIVE_API_KEY] = apiKey
        }
    }

    suspend fun updateGoogleDriveApiSecret(apiSecret: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_DRIVE_API_SECRET] = apiSecret
        }
    }

    suspend fun getGoogleDriveApiKey(): String {
        return context.dataStore.data.map { it[GOOGLE_DRIVE_API_KEY] ?: "" }.first()
    }

    suspend fun getGoogleDriveApiSecret(): String {
        return context.dataStore.data.map { it[GOOGLE_DRIVE_API_SECRET] ?: "" }.first()
    }

    suspend fun updateGoogleDriveAccessToken(token: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_DRIVE_ACCESS_TOKEN] = token
        }
    }

    suspend fun updateAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_BACKUP_ENABLED] = enabled
        }
    }

    suspend fun updateBackupFrequency(frequency: String) {
        context.dataStore.edit { preferences ->
            preferences[BACKUP_FREQUENCY] = frequency
        }
    }

    suspend fun updateExportFormat(format: String) {
        context.dataStore.edit { preferences ->
            preferences[EXPORT_FORMAT] = format
        }
    }

    suspend fun getExportFormat(): String {
        return context.dataStore.data.map { it[EXPORT_FORMAT] ?: "json" }.first()
    }

    suspend fun updateLastBackupTime(timestamp: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_BACKUP_TIME] = timestamp
        }
    }

    suspend fun getLastBackupTime(): Long {
        return context.dataStore.data.map { it[LAST_BACKUP_TIME] ?: 0L }.first()
    }

    // Blocking version for use in non-suspend contexts (use with caution)
    fun getAutoBackupFrequencyBlocking(): String {
        return try {
            kotlinx.coroutines.runBlocking {
                context.dataStore.data.map { it[BACKUP_FREQUENCY] ?: "daily" }.first()
            }
        } catch (e: Exception) {
            "daily"
        }
    }

    suspend fun getGoogleDriveAccountName(): String {
        return context.dataStore.data.map { it[GOOGLE_DRIVE_ACCOUNT_NAME] ?: "" }.first()
    }

    suspend fun updateGoogleDriveAccountName(accountName: String) {
        context.dataStore.edit { preferences ->
            preferences[GOOGLE_DRIVE_ACCOUNT_NAME] = accountName
        }
    }

    suspend fun getGoogleDriveAccessToken(): String {
        return context.dataStore.data.map { it[GOOGLE_DRIVE_ACCESS_TOKEN] ?: "" }.first()
    }

    suspend fun isAutoBackupEnabled(): Boolean {
        return context.dataStore.data.map { it[AUTO_BACKUP_ENABLED] ?: false }.first()
    }

    suspend fun updateAutoBackupFrequency(frequency: String) {
        context.dataStore.edit { preferences ->
            preferences[BACKUP_FREQUENCY] = frequency
        }
    }

    suspend fun getAutoBackupFrequency(): String {
        return context.dataStore.data.map { it[BACKUP_FREQUENCY] ?: "daily" }.first()
    }

    suspend fun updateSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SYNC_ENABLED] = enabled
        }
    }

    suspend fun updateEncryptionEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ENCRYPTION_ENABLED] = enabled
        }
    }

    suspend fun updateBiometricAuthEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BIOMETRIC_AUTH_ENABLED] = enabled
        }
    }

    suspend fun updateHidePrivateNotes(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HIDE_PRIVATE_NOTES] = enabled
        }
    }

    suspend fun updateReminderNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun updateShowWordCount(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_WORD_COUNT] = show
        }
    }

    suspend fun updateShowReadingTime(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_READING_TIME] = show
        }
    }

    suspend fun updateConfirmDelete(confirm: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[CONFIRM_DELETE] = confirm
        }
    }

    suspend fun updateShowUndoDelete(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_UNDO_DELETE] = show
        }
    }

    suspend fun updateDetectDuplicates(detect: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DETECT_DUPLICATES] = detect
        }
    }

    suspend fun updateSearchHistoryEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SEARCH_HISTORY_ENABLED] = enabled
        }
    }

    suspend fun updateMaxVersionHistory(max: Int) {
        context.dataStore.edit { preferences ->
            preferences[MAX_VERSION_HISTORY] = max
        }
    }

    suspend fun updateEnableMarkdownPreview(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ENABLE_MARKDOWN_PREVIEW] = enabled
        }
    }

    suspend fun updateAIAutoTagging(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AI_AUTO_TAGGING] = enabled
        }
    }

    suspend fun updateAIAutoCategorization(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AI_AUTO_CATEGORIZATION] = enabled
        }
    }

    suspend fun updateAISummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AI_SUMMARY_ENABLED] = enabled
        }
    }

    suspend fun updateOCREnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[OCR_ENABLED] = enabled
        }
    }

    suspend fun updateVoiceToTextEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[VOICE_TO_TEXT_ENABLED] = enabled
        }
    }

    suspend fun updateSpellCheckEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SPELL_CHECK_ENABLED] = enabled
        }
    }

    suspend fun updateNotificationVibration(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATION_VIBRATION] = enabled
        }
    }

    // Getter functions for toggle states
    suspend fun getEnableMarkdownPreview(): Boolean {
        return context.dataStore.data.map { it[ENABLE_MARKDOWN_PREVIEW] ?: true }.first()
    }

    suspend fun getAutoBackupEnabled(): Boolean {
        return context.dataStore.data.map { it[AUTO_BACKUP_ENABLED] ?: false }.first()
    }

    suspend fun getAIAutoTagging(): Boolean {
        return context.dataStore.data.map { it[AI_AUTO_TAGGING] ?: false }.first()
    }

    suspend fun getAISummaryEnabled(): Boolean {
        return context.dataStore.data.map { it[AI_SUMMARY_ENABLED] ?: false }.first()
    }

    suspend fun getEncryptionEnabled(): Boolean {
        return context.dataStore.data.map { it[ENCRYPTION_ENABLED] ?: false }.first()
    }

    suspend fun getBiometricAuthEnabled(): Boolean {
        return context.dataStore.data.map { it[BIOMETRIC_AUTH_ENABLED] ?: false }.first()
    }

    suspend fun getHidePrivateNotes(): Boolean {
        return context.dataStore.data.map { it[HIDE_PRIVATE_NOTES] ?: false }.first()
    }

    suspend fun getReminderNotificationsEnabled(): Boolean {
        return context.dataStore.data.map { it[REMINDER_NOTIFICATIONS_ENABLED] ?: true }.first()
    }

    suspend fun getDetectDuplicates(): Boolean {
        return context.dataStore.data.map { it[DETECT_DUPLICATES] ?: true }.first()
    }

    suspend fun getSearchHistoryEnabled(): Boolean {
        return context.dataStore.data.map { it[SEARCH_HISTORY_ENABLED] ?: true }.first()
    }

    suspend fun getOCREnabled(): Boolean {
        return context.dataStore.data.map { it[OCR_ENABLED] ?: true }.first()
    }

    suspend fun getVoiceToTextEnabled(): Boolean {
        return context.dataStore.data.map { it[VOICE_TO_TEXT_ENABLED] ?: true }.first()
    }

    suspend fun getSpellCheckEnabled(): Boolean {
        return context.dataStore.data.map { it[SPELL_CHECK_ENABLED] ?: true }.first()
    }

    suspend fun getNotificationVibration(): Boolean {
        return context.dataStore.data.map { it[NOTIFICATION_VIBRATION] ?: true }.first()
    }

    // Get all API keys (for settings screen)
    suspend fun getAllApiKeys(): Map<String, String> {
        return mapOf(
            "gemini" to getGeminiApiKey(),
            "openai" to getOpenaiApiKey(),
            "qwen" to getQwenApiKey(),
            "deepseek" to getDeepseekApiKey()
        )
    }
}
