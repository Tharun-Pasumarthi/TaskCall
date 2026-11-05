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
    val onboardingCompleted: Boolean = false,

    // Call screen customization
    val callerName: String = "TaskCall Assistant",
    val callerAvatar: String = "phone", // phone, shield, star, fire, robot, crown
    val callAnimation: String = "sonar", // sonar, pulse, wave, radar
    val vibrationPattern: String = "heartbeat", // heartbeat, continuous, urgent, gentle
    val ringtonePreset: String = "classic", // classic, zen, urgent, digital
    val autoSnoozeTimeoutSeconds: Int = 30, // 15, 30, 45, 60

    // Urgency engine
    val autoUrgencyEscalation: Boolean = true,
    val gentlePreReminderEnabled: Boolean = true,

    // Duration Intelligence
    val durationIntelligenceEnabled: Boolean = true,

    // Buddy Voice Assistant
    val buddyWakePhraseEnabled: Boolean = true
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

        val CALLER_NAME = stringPreferencesKey("caller_name")
        val CALLER_AVATAR = stringPreferencesKey("caller_avatar")
        val CALL_ANIMATION = stringPreferencesKey("call_animation")
        val VIBRATION_PATTERN = stringPreferencesKey("vibration_pattern")
        val RINGTONE_PRESET = stringPreferencesKey("ringtone_preset")
        val AUTO_SNOOZE_TIMEOUT = intPreferencesKey("auto_snooze_timeout")

        val AUTO_URGENCY_ESCALATION = booleanPreferencesKey("auto_urgency_escalation")
        val GENTLE_PRE_REMINDER = booleanPreferencesKey("gentle_pre_reminder")
        val DURATION_INTELLIGENCE = booleanPreferencesKey("duration_intelligence")
        val BUDDY_WAKE_PHRASE = booleanPreferencesKey("buddy_wake_phrase")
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

        val callerName = preferences[PreferencesKeys.CALLER_NAME] ?: "TaskCall Assistant"
        val callerAvatar = preferences[PreferencesKeys.CALLER_AVATAR] ?: "phone"
        val callAnimation = preferences[PreferencesKeys.CALL_ANIMATION] ?: "sonar"
        val vibrationPattern = preferences[PreferencesKeys.VIBRATION_PATTERN] ?: "heartbeat"
        val ringtonePreset = preferences[PreferencesKeys.RINGTONE_PRESET] ?: "classic"
        val autoSnoozeTimeout = preferences[PreferencesKeys.AUTO_SNOOZE_TIMEOUT] ?: 30

        val autoUrgency = preferences[PreferencesKeys.AUTO_URGENCY_ESCALATION] ?: true
        val gentlePreReminder = preferences[PreferencesKeys.GENTLE_PRE_REMINDER] ?: true
        val durationIntel = preferences[PreferencesKeys.DURATION_INTELLIGENCE] ?: true
        val wakePhrase = preferences[PreferencesKeys.BUDDY_WAKE_PHRASE] ?: true

        UserSettings(
            theme = try { AppTheme.valueOf(themeStr) } catch (e: Exception) { AppTheme.SYSTEM },
            defaultReminderType = ReminderType.fromName(reminderTypeStr),
            defaultSnoozeMinutes = snoozeMin,
            maxSnoozeCount = maxSnooze,
            vibrationEnabled = vibration,
            soundEnabled = sound,
            defaultCategory = category,
            warnOverlappingTasks = warnOverlap,
            onboardingCompleted = onboarding,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callAnimation = callAnimation,
            vibrationPattern = vibrationPattern,
            ringtonePreset = ringtonePreset,
            autoSnoozeTimeoutSeconds = autoSnoozeTimeout,
            autoUrgencyEscalation = autoUrgency,
            gentlePreReminderEnabled = gentlePreReminder,
            durationIntelligenceEnabled = durationIntel,
            buddyWakePhraseEnabled = wakePhrase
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

    suspend fun setWarnOverlappingTasks(warn: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.WARN_OVERLAPPING] = warn }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setCallerName(name: String) {
        context.dataStore.edit { it[PreferencesKeys.CALLER_NAME] = name }
    }

    suspend fun setCallerAvatar(avatar: String) {
        context.dataStore.edit { it[PreferencesKeys.CALLER_AVATAR] = avatar }
    }

    suspend fun setCallAnimation(animation: String) {
        context.dataStore.edit { it[PreferencesKeys.CALL_ANIMATION] = animation }
    }

    suspend fun setVibrationPattern(pattern: String) {
        context.dataStore.edit { it[PreferencesKeys.VIBRATION_PATTERN] = pattern }
    }

    suspend fun setRingtonePreset(preset: String) {
        context.dataStore.edit { it[PreferencesKeys.RINGTONE_PRESET] = preset }
    }

    suspend fun setAutoSnoozeTimeoutSeconds(seconds: Int) {
        context.dataStore.edit { it[PreferencesKeys.AUTO_SNOOZE_TIMEOUT] = seconds }
    }

    suspend fun setAutoUrgencyEscalation(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.AUTO_URGENCY_ESCALATION] = enabled }
    }

    suspend fun setGentlePreReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.GENTLE_PRE_REMINDER] = enabled }
    }

    suspend fun setDurationIntelligenceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.DURATION_INTELLIGENCE] = enabled }
    }

    suspend fun setBuddyWakePhraseEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.BUDDY_WAKE_PHRASE] = enabled }
    }
}
