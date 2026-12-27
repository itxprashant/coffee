package com.coffee.app.sync

import android.content.Context
import com.coffee.app.features.diary.LifeLogSyncConfig

class SyncPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var lastPullSince: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_PULL_SINCE, value).apply()

    var lastPullSinceHabits: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE_HABITS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_PULL_SINCE_HABITS, value).apply()

    var lastPullSinceHabitCompletions: Long
        get() = prefs.getLong(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS, value).apply()

    var lastSyncedAt: Long?
        get() = prefs.getLong(KEY_LAST_SYNCED_AT, -1L).takeIf { it >= 0L }
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_LAST_SYNCED_AT) else putLong(KEY_LAST_SYNCED_AT, value)
            }.apply()
        }

    fun readConfig(): LifeLogSyncConfig? {
        val baseUrl = prefs.getString(KEY_BASE_URL, null)?.trim().orEmpty()
        val username = prefs.getString(KEY_USERNAME, null)?.trim().orEmpty()
        val password = prefs.getString(KEY_PASSWORD, null).orEmpty()
        if (baseUrl.isBlank() || username.isBlank() || password.isBlank()) return null
        return LifeLogSyncConfig(
            baseUrl = baseUrl.trimEnd('/'),
            username = username,
            password = password,
        )
    }

    fun saveConfig(config: LifeLogSyncConfig) {
        prefs.edit()
            .putString(KEY_BASE_URL, config.baseUrl.trimEnd('/'))
            .putString(KEY_USERNAME, config.username.trim())
            .putString(KEY_PASSWORD, config.password)
            .apply()
    }

    fun clearConfig() {
        prefs.edit()
            .remove(KEY_BASE_URL)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .remove(KEY_LAST_PULL_SINCE)
            .remove(KEY_LAST_PULL_SINCE_HABITS)
            .remove(KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS)
            .remove(KEY_LAST_SYNCED_AT)
            .apply()
    }

    companion object {
        private const val PREFS = "coffee_sync_prefs"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_LAST_PULL_SINCE = "last_pull_since"
        private const val KEY_LAST_PULL_SINCE_HABITS = "last_pull_since_habits"
        private const val KEY_LAST_PULL_SINCE_HABIT_COMPLETIONS = "last_pull_since_habit_completions"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at"
    }
}
