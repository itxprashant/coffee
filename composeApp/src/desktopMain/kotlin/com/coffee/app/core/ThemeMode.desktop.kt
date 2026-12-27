package com.coffee.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.util.prefs.Preferences

private val prefs: Preferences = Preferences.userRoot().node("com/coffee/app")
private const val KEY_DARK = "theme_dark"

@Composable
actual fun rememberThemeMode(): ThemeModeState {
    var isDark by remember { mutableStateOf(prefs.getBoolean(KEY_DARK, false)) }

    return remember(isDark) {
        ThemeModeState(
            isDark = isDark,
            toggle = {
                isDark = !isDark
                prefs.putBoolean(KEY_DARK, isDark)
            },
        )
    }
}
