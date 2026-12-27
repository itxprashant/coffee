package com.coffee.app.design

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Tokyo Night — https://github.com/enkia/tokyo-night-vscode-theme
private val TnBackground = Color(0xFF1A1B26)
private val TnBackgroundDark = Color(0xFF16161E)
private val TnSurface = Color(0xFF1F2335)
private val TnSurfaceRaised = Color(0xFF24283B)
private val TnSurfaceHighlight = Color(0xFF292E42)
private val TnSurfacePanel = Color(0xFF32344A)

private val TnForeground = Color(0xFFC0CAF5)
private val TnForegroundMuted = Color(0xFFA9B1D6)
private val TnForegroundFaint = Color(0xFF787C99)

private val TnBlue = Color(0xFF7AA2F7)
private val TnBlueDeep = Color(0xFF283457)
private val TnMagenta = Color(0xFFBB9AF7)
private val TnMagentaDeep = Color(0xFF3D2E5C)
private val TnGreen = Color(0xFF9ECE6A)
private val TnGreenDeep = Color(0xFF2A3A20)
private val TnOrange = Color(0xFFFF9E64)
private val TnOrangeDeep = Color(0xFF4A3020)
private val TnYellow = Color(0xFFE0AF68)
private val TnRed = Color(0xFFF7768E)
private val TnRedDeep = Color(0xFF5C2B32)

private val TnOutline = Color(0xFF3B4261)
private val TnOutlineVariant = Color(0xFF292E42)

val CoffeeTokyoNightColorScheme = darkColorScheme(
    primary = TnBlue,
    onPrimary = TnBackground,
    primaryContainer = TnBlueDeep,
    onPrimaryContainer = TnForeground,

    secondary = TnMagenta,
    onSecondary = TnBackground,
    secondaryContainer = TnMagentaDeep,
    onSecondaryContainer = Color(0xFFDDD6F3),

    tertiary = TnGreen,
    onTertiary = TnBackground,
    tertiaryContainer = TnGreenDeep,
    onTertiaryContainer = Color(0xFFD5E8C4),

    background = TnBackground,
    onBackground = TnForeground,

    surface = TnSurface,
    onSurface = TnForeground,
    surfaceVariant = TnSurfaceHighlight,
    onSurfaceVariant = TnForegroundMuted,

    surfaceContainerLowest = TnBackgroundDark,
    surfaceContainerLow = TnBackground,
    surfaceContainer = TnSurfaceRaised,
    surfaceContainerHigh = TnSurfaceHighlight,
    surfaceContainerHighest = TnSurfacePanel,

    outline = TnOutline,
    outlineVariant = TnOutlineVariant,

    error = TnRed,
    onError = TnBackground,
    errorContainer = TnRedDeep,
    onErrorContainer = Color(0xFFF4D6DB),

    scrim = Color(0xCC1A1B26),
)

val CoffeeTokyoNightExtendedColors = CoffeeExtendedColors(
    success = TnGreen,
    onSuccess = TnBackground,
    successContainer = TnGreenDeep,
    onSuccessContainer = Color(0xFFD5E8C4),
    terracotta = TnOrange,
    terracottaContainer = TnOrangeDeep,
    honey = TnYellow,
    honeyDeep = TnBlue,
    mutedText = TnForegroundMuted,
    faintText = TnForegroundFaint,
    warmShadow = Color(0x40000000),
)
