package com.coffee.app.core

import androidx.compose.runtime.Composable

class ThemeModeState(
    val isDark: Boolean,
    val toggle: () -> Unit,
)

@Composable
expect fun rememberThemeMode(): ThemeModeState
