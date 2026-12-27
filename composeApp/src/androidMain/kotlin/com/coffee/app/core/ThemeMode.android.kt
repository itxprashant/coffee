package com.coffee.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberThemeMode(): ThemeModeState {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { ThemePreferences(context) }
    var isDark by remember { mutableStateOf(prefs.isDark()) }

    return remember(isDark) {
        ThemeModeState(
            isDark = isDark,
            toggle = {
                isDark = !isDark
                prefs.setDark(isDark)
            },
        )
    }
}
