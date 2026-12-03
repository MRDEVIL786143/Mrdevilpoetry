package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppThemeMode
import com.example.domain.model.ReadingTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mr_devil_settings")

data class UserPreferences(
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,
    val readingTheme: ReadingTheme = ReadingTheme.BLACK,
    val fontSizeSp: Float = 24f,
    val lineSpacingMultiplier: Float = 1.95f,
    val showRomanUrdu: Boolean = true,
    val poetrySyncUrl: String = DEFAULT_POETRY_URL,
    val dailyNotificationEnabled: Boolean = false,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val syncNotificationEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val isSeeded: Boolean = false,
    val syncResumeUrl: String = "",
    val syncParsedOffset: Int = 0,
    val communityDisplayName: String = "",
    val autoGrowEnabled: Boolean = false,
    val autoGrowCountPerCategory: Int = 5
) {
    companion object {
        const val DEFAULT_POETRY_URL =
            "https://raw.githubusercontent.com/MRDEVIL786143/REPO_NAME/main/poetry.json"
    }
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val READING_THEME = stringPreferencesKey("reading_theme")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING_MULTIPLIER = floatPreferencesKey("line_spacing_multiplier")
        val SHOW_ROMAN_URDU = booleanPreferencesKey("show_roman_urdu")
        val POETRY_SYNC_URL = stringPreferencesKey("poetry_sync_url")
        val DAILY_NOTIFICATION_ENABLED = booleanPreferencesKey("daily_notification_enabled")
        val NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val NOTIFICATION_MINUTE = intPreferencesKey("notification_minute")
        val SYNC_NOTIFICATION_ENABLED = booleanPreferencesKey("sync_notification_enabled")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val IS_SEEDED = booleanPreferencesKey("is_seeded")
        val SYNC_RESUME_URL = stringPreferencesKey("sync_resume_url")
        val SYNC_PARSED_OFFSET = intPreferencesKey("sync_parsed_offset")
        val COMMUNITY_DISPLAY_NAME = stringPreferencesKey("community_display_name")
        val AUTO_GROW_ENABLED = booleanPreferencesKey("auto_grow_enabled")
        val AUTO_GROW_COUNT_PER_CATEGORY = intPreferencesKey("auto_grow_count_per_category")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appThemeMode = prefs[Keys.APP_THEME_MODE]?.let { name ->
                AppThemeMode.entries.find { it.name == name }
            } ?: AppThemeMode.DARK,
            readingTheme = prefs[Keys.READING_THEME]?.let { name ->
                ReadingTheme.entries.find { it.name == name }
            } ?: ReadingTheme.BLACK,
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 24f).coerceIn(16f, 38f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING_MULTIPLIER] ?: 1.95f).coerceIn(1.4f, 2.8f),
            showRomanUrdu = prefs[Keys.SHOW_ROMAN_URDU] ?: true,
            poetrySyncUrl = prefs[Keys.POETRY_SYNC_URL]?.takeIf { it.isNotBlank() }
                ?: UserPreferences.DEFAULT_POETRY_URL,
            dailyNotificationEnabled = prefs[Keys.DAILY_NOTIFICATION_ENABLED] ?: false,
            notificationHour = prefs[Keys.NOTIFICATION_HOUR] ?: 9,
            notificationMinute = prefs[Keys.NOTIFICATION_MINUTE] ?: 0,
            syncNotificationEnabled = prefs[Keys.SYNC_NOTIFICATION_ENABLED] ?: true,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
            isSeeded = prefs[Keys.IS_SEEDED] ?: false,
            syncResumeUrl = prefs[Keys.SYNC_RESUME_URL] ?: "",
            syncParsedOffset = prefs[Keys.SYNC_PARSED_OFFSET] ?: 0,
            communityDisplayName = prefs[Keys.COMMUNITY_DISPLAY_NAME] ?: "",
            autoGrowEnabled = prefs[Keys.AUTO_GROW_ENABLED] ?: false,
            autoGrowCountPerCategory = prefs[Keys.AUTO_GROW_COUNT_PER_CATEGORY] ?: 5
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun setReadingTheme(theme: ReadingTheme) {
        context.dataStore.edit { it[Keys.READING_THEME] = theme.name }
    }

    suspend fun setFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(16f, 38f) }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        context.dataStore.edit { it[Keys.LINE_SPACING_MULTIPLIER] = multiplier.coerceIn(1.4f, 2.8f) }
    }

    suspend fun setShowRomanUrdu(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ROMAN_URDU] = show }
    }

    suspend fun setPoetrySyncUrl(url: String) {
        context.dataStore.edit {
            it[Keys.POETRY_SYNC_URL] = url.trim().ifBlank { UserPreferences.DEFAULT_POETRY_URL }
        }
    }

    suspend fun setDailyNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setNotificationTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
            it[Keys.NOTIFICATION_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setSyncNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SYNC_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }

    suspend fun setSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.IS_SEEDED] = seeded }
    }

    suspend fun setSyncCheckpoint(url: String, parsedOffset: Int) {
        context.dataStore.edit {
            it[Keys.SYNC_RESUME_URL] = url
            it[Keys.SYNC_PARSED_OFFSET] = parsedOffset
        }
    }

    suspend fun setCommunityDisplayName(name: String) {
        context.dataStore.edit { it[Keys.COMMUNITY_DISPLAY_NAME] = name.trim() }
    }

    suspend fun setAutoGrowEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_GROW_ENABLED] = enabled }
    }

    suspend fun setAutoGrowCountPerCategory(count: Int) {
        context.dataStore.edit { it[Keys.AUTO_GROW_COUNT_PER_CATEGORY] = count }
    }
}
