package com.coffee.app.sync

import com.coffee.app.features.diary.LifeLogSyncConfig
import java.util.prefs.Preferences

class DesktopSyncPreferences {
    private val prefs: Preferences = Preferences.userRoot().node("com/coffee/app/sync")

    var lastPullSince: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE, 0L)
        set(value) = prefs.putLong(KEY_LAST_PULL_SINCE, value)

    var lastPullSinceHabits: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE_HABITS, 0L)
        set(value) = prefs.putLong(KEY_LAST_PULL_SINCE_HABITS, value)

    var lastPullSinceHabitCompletions: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS, 0L)
        set(value) = prefs.putLong(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS, value)

    var lastSyncedAt: Long?
        get() = prefs.getLong(KEY_LAST_SYNCED_AT, -1L).takeIf { it >= 0L }
        set(value) {
            if (value == null) prefs.remove(KEY_LAST_SYNCED_AT) else prefs.putLong(KEY_LAST_SYNCED_AT, value)
        }

    fun readConfig(): LifeLogSyncConfig? {
        val baseUrl = prefs.get(KEY_BASE_URL, "").trim()
        val username = prefs.get(KEY_USERNAME, "").trim()
        val password = prefs.get(KEY_PASSWORD, "")
        if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) return null
        return LifeLogSyncConfig(
            baseUrl = baseUrl.trimEnd('/'),
            username = username,
            password = password,
        )
    }

    fun saveConfig(config: LifeLogSyncConfig) {
        prefs.put(KEY_BASE_URL, config.baseUrl.trimEnd('/'))
        prefs.put(KEY_USERNAME, config.username.trim())
        prefs.put(KEY_PASSWORD, config.password)
    }

    fun clearConfig() {
        prefs.remove(KEY_BASE_URL)
        prefs.remove(KEY_USERNAME)
        prefs.remove(KEY_PASSWORD)
        prefs.remove(KEY_LAST_PULL_SINCE)
        prefs.remove(KEY_LAST_PULL_SINCE_HABITS)
        prefs.remove(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS)
        prefs.remove(KEY_LAST_SYNCED_AT)
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_LAST_PULL_SINCE = "last_pull_since"
        private const val KEY_LAST_PULL_SINCE_HABITS = "last_pull_since_habits"
        private const val KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS = "last_pull_since_habit_completions"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at"
    }
}
