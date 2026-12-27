package com.coffee.app.core

import android.content.Context

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isDark(): Boolean = prefs.getBoolean(KEY_DARK, false)

    fun setDark(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK, enabled).apply()
    }

    companion object {
        private const val PREFS = "coffee_prefs"
        private const val KEY_DARK = "dark_theme"
    }
}
