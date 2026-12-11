package com.pamn.foco.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Cuánto antes de la hora límite salta el recordatorio. */
enum class ReminderOffset(val minutes: Long, val label: String) {
    MIN_15(15, "15 min"),
    HOUR_1(60, "1 hora"),
    DAY_1(24 * 60, "1 día");

    val millis: Long get() = minutes * 60_000
}

// Ajustes que solo afectan a este móvil (tema, notificaciones y antelación del aviso), así que van en SharedPreferences y no en Firestore.
// Se exponen como StateFlow para que el tema cambie al momento en toda la app.
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("foco_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _reminderOffset = MutableStateFlow(readReminderOffset())
    val reminderOffset: StateFlow<ReminderOffset> = _reminderOffset.asStateFlow()

    // Para pedir el permiso de notificaciones una sola vez al entrar; después, desde Ajustes
    val notificationPromptShown: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATION_PROMPT, false)

    fun markNotificationPromptShown() {
        prefs.edit().putBoolean(KEY_NOTIFICATION_PROMPT, true).apply()
    }

    // El diálogo que explica lo del Campus Virtual solo sale la primera vez
    val campusIntroShown: Boolean
        get() = prefs.getBoolean(KEY_CAMPUS_INTRO, false)

    fun markCampusIntroShown() {
        prefs.edit().putBoolean(KEY_CAMPUS_INTRO, true).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
        _notificationsEnabled.value = enabled
    }

    fun setReminderOffset(offset: ReminderOffset) {
        prefs.edit().putString(KEY_REMINDER_OFFSET, offset.name).apply()
        _reminderOffset.value = offset
    }

    private fun readReminderOffset(): ReminderOffset {
        val saved = prefs.getString(KEY_REMINDER_OFFSET, null)
        return ReminderOffset.entries.firstOrNull { it.name == saved } ?: ReminderOffset.HOUR_1
    }

    private fun readThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME, null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_NOTIFICATION_PROMPT = "notification_prompt_shown"
        const val KEY_REMINDER_OFFSET = "reminder_offset"
        const val KEY_CAMPUS_INTRO = "campus_intro_shown"
    }
}
