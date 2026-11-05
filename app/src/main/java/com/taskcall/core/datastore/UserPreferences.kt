package com.taskcall.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.taskcall.core.model.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val defaultReminderType: ReminderType = ReminderType.CALL_STYLE,
    val defaultSnoozeMinutes: Int = 10,
    val maxSnoozeCount: Int = 3,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val defaultCategory: String = "Personal",
    val warnOverlappingTasks: Boolean = true,
    val onboardingCompleted: Boolean = false
)

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val context: Context
) {
    private object PreferencesKeys {
        val THEME = stringPreferencesKey("app_theme")
        val DEFAULT_REMINDER_TYPE = stringPreferencesKey("default_reminder_type")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val MAX_SNOOZE_COUNT = intPreferencesKey("max_snooze_count")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val WARN_OVERLAPPING = booleanPreferencesKey("warn_overlapping")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { preferences ->
        val themeStr = preferences[PreferencesKeys.THEME] ?: AppTheme.SYSTEM.name
        val reminderTypeStr = preferences[PreferencesKeys.DEFAULT_REMINDER_TYPE] ?: ReminderType.CALL_STYLE.name
        val snoozeMin = preferences[PreferencesKeys.DEFAULT_SNOOZE_MINUTES] ?: 10
        val maxSnooze = preferences[PreferencesKeys.MAX_SNOOZE_COUNT] ?: 3
        val vibration = preferences[PreferencesKeys.VIBRATION_ENABLED] ?: true
        val sound = preferences[PreferencesKeys.SOUND_ENABLED] ?: true
        val category = preferences[PreferencesKeys.DEFAULT_CATEGORY] ?: "Personal"
        val warnOverlap = preferences[PreferencesKeys.WARN_OVERLAPPING] ?: true
        val onboarding = preferences[PreferencesKeys.ONBOARDING_COMPLETED] ?: false

        UserSettings(
            theme = try { AppTheme.valueOf(themeStr) } catch (e: Exception) { AppTheme.SYSTEM },
            defaultReminderType = ReminderType.fromName(reminderTypeStr),
            defaultSnoozeMinutes = snoozeMin,
            maxSnoozeCount = maxSnooze,
            vibrationEnabled = vibration,
            soundEnabled = sound,
            defaultCategory = category,
            warnOverlappingTasks = warnOverlap,
            onboardingCompleted = onboarding
        )
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { it[PreferencesKeys.THEME] = theme.name }
    }

    suspend fun setDefaultReminderType(type: ReminderType) {
        context.dataStore.edit { it[PreferencesKeys.DEFAULT_REMINDER_TYPE] = type.name }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[PreferencesKeys.DEFAULT_SNOOZE_MINUTES] = minutes }
    }

    suspend fun setMaxSnoozeCount(count: Int) {
        context.dataStore.edit { it[PreferencesKeys.MAX_SNOOZE_COUNT] = count }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.SOUND_ENABLED] = enabled }
    }

    suspend fun setDefaultCategory(category: String) {
        context.dataStore.edit { it[PreferencesKeys.DEFAULT_CATEGORY] = category }
    }

    suspend fun setWarnOverlapping(warn: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.WARN_OVERLAPPING] = warn }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETED] = completed }
    }
}

