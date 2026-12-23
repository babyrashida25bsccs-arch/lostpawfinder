package com.lostpawfinder.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class NotificationPrefs(
    val nearbyMissing: Boolean = true,
    val nearbyFound: Boolean = true,
    val photoMatches: Boolean = true,
    val sightings: Boolean = true,
    val messages: Boolean = true
)

class SessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeUserId = MutableStateFlow(prefs.getString(KEY_USER_ID, null))
    val activeUserId: StateFlow<String?> = _activeUserId.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _notificationPrefs = MutableStateFlow(loadNotificationPrefs())
    val notificationPrefs: StateFlow<NotificationPrefs> = _notificationPrefs.asStateFlow()

    var hasSeededSampleData: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) = prefs.edit().putBoolean(KEY_SEEDED, value).apply()

    var hasSeenOnboarding: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    fun setActiveUser(userId: String?) {
        prefs.edit().putString(KEY_USER_ID, userId).apply()
        _activeUserId.value = userId
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun updateNotificationPrefs(updated: NotificationPrefs) {
        prefs.edit()
            .putBoolean(KEY_PREF_MISSING, updated.nearbyMissing)
            .putBoolean(KEY_PREF_FOUND, updated.nearbyFound)
            .putBoolean(KEY_PREF_MATCHES, updated.photoMatches)
            .putBoolean(KEY_PREF_SIGHTINGS, updated.sightings)
            .putBoolean(KEY_PREF_MESSAGES, updated.messages)
            .apply()
        _notificationPrefs.value = updated
    }

    private fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    private fun loadNotificationPrefs(): NotificationPrefs = NotificationPrefs(
        nearbyMissing = prefs.getBoolean(KEY_PREF_MISSING, true),
        nearbyFound = prefs.getBoolean(KEY_PREF_FOUND, true),
        photoMatches = prefs.getBoolean(KEY_PREF_MATCHES, true),
        sightings = prefs.getBoolean(KEY_PREF_SIGHTINGS, true),
        messages = prefs.getBoolean(KEY_PREF_MESSAGES, true)
    )

    companion object {
        private const val PREFS_NAME = "lostpaw_session_prefs"
        private const val KEY_USER_ID = "active_user_id"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SEEDED = "sample_data_seeded_v1"
        private const val KEY_ONBOARDING = "onboarding_seen"
        private const val KEY_PREF_MISSING = "notif_nearby_missing"
        private const val KEY_PREF_FOUND = "notif_nearby_found"
        private const val KEY_PREF_MATCHES = "notif_photo_matches"
        private const val KEY_PREF_SIGHTINGS = "notif_sightings"
        private const val KEY_PREF_MESSAGES = "notif_messages"
        const val DEFAULT_USER_ID = "local_owner_1"
    }
}
