package com.coffee.app.design

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Warm cafe palette. Every neutral is tinted toward the coffee hue; no pure black or white.
internal val Espresso = Color(0xFF3D2F28)
internal val Mocha = Color(0xFF6E5A4E)
internal val MochaSoft = Color(0xFF8C7868)

internal val LatteFoam = Color(0xFFF8F3EC)
internal val Cream = Color(0xFFFDFAF4)
internal val CreamRaised = Color(0xFFFFFCF7)
internal val CreamPanel = Color(0xFFEDE3D6)
internal val CreamSunk = Color(0xFFEFE7DA)

internal val Honey = Color(0xFFD69A52)
internal val HoneyDeep = Color(0xFFB97E31)
internal val HoneyTint = Color(0xFFF6E3C6)

internal val Terracotta = Color(0xFFC5765E)
internal val TerracottaTint = Color(0xFFF3D9CF)

internal val Sage = Color(0xFF6E8C66)
internal val SageTint = Color(0xFFDDE7D6)

internal val Clay = Color(0xFFC2503C)
internal val ClayTint = Color(0xFFF4D6CE)

internal val Outline = Color(0xFFDBCDBD)
internal val OutlineStrong = Color(0xFFC7B6A2)

internal val WarmWhite = Color(0xFFFFF9F1)

// Night cafe — deep warm browns, no pure black or white.
internal val NightEspresso = Color(0xFF1E1814)
internal val NightSurface = Color(0xFF2A211C)
internal val NightSurfaceRaised = Color(0xFF322820)
internal val NightSurfacePanel = Color(0xFF3A2F28)
internal val NightSurfaceSunk = Color(0xFF241D19)

internal val NightOnSurface = Color(0xFFF4ECE1)
internal val NightOnSurfaceVariant = Color(0xFFC7B6A2)
internal val NightOnSurfaceFaint = Color(0xFF8C7868)

internal val NightHoney = Color(0xFFE8B978)
internal val NightHoneyDeep = Color(0xFFD69A52)
internal val NightHoneyTint = Color(0xFF5A3D12)

internal val NightTerracotta = Color(0xFFD4927E)
internal val NightTerracottaTint = Color(0xFF5E2718)

internal val NightSage = Color(0xFF8FAA87)
internal val NightSageTint = Color(0xFF2C3D27)

internal val NightClay = Color(0xFFE07A66)
internal val NightClayTint = Color(0xFF5E2118)

internal val NightOutline = Color(0xFF4A3F38)
internal val NightOutlineVariant = Color(0xFF3A2F28)

val CoffeeLightColorScheme = lightColorScheme(
    primary = Honey,
    onPrimary = Espresso,
    primaryContainer = HoneyTint,
    onPrimaryContainer = Color(0xFF5A3D12),

    secondary = Terracotta,
    onSecondary = WarmWhite,
    secondaryContainer = TerracottaTint,
    onSecondaryContainer = Color(0xFF5E2718),

    tertiary = Sage,
    onTertiary = WarmWhite,
    tertiaryContainer = SageTint,
    onTertiaryContainer = Color(0xFF2C3D27),

    background = LatteFoam,
    onBackground = Espresso,

    surface = Cream,
    onSurface = Espresso,
    surfaceVariant = CreamPanel,
    onSurfaceVariant = Mocha,

    surfaceContainerLowest = CreamRaised,
    surfaceContainerLow = Cream,
    surfaceContainer = Color(0xFFF4ECE1),
    surfaceContainerHigh = CreamPanel,
    surfaceContainerHighest = CreamSunk,

    outline = OutlineStrong,
    outlineVariant = Outline,

    error = Clay,
    onError = WarmWhite,
    errorContainer = ClayTint,
    onErrorContainer = Color(0xFF5E2118),

    scrim = Color(0xCC2A211C),
)

val CoffeeDarkColorScheme = darkColorScheme(
    primary = NightHoney,
    onPrimary = NightEspresso,
    primaryContainer = NightHoneyTint,
    onPrimaryContainer = Color(0xFFF6E3C6),

    secondary = NightTerracotta,
    onSecondary = NightEspresso,
    secondaryContainer = NightTerracottaTint,
    onSecondaryContainer = Color(0xFFF3D9CF),

    tertiary = NightSage,
    onTertiary = NightEspresso,
    tertiaryContainer = NightSageTint,
    onTertiaryContainer = Color(0xFFDDE7D6),

    background = NightEspresso,
    onBackground = NightOnSurface,

    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfacePanel,
    onSurfaceVariant = NightOnSurfaceVariant,

    surfaceContainerLowest = NightSurfaceRaised,
    surfaceContainerLow = NightSurface,
    surfaceContainer = Color(0xFF342A24),
    surfaceContainerHigh = NightSurfacePanel,
    surfaceContainerHighest = NightSurfaceSunk,

    outline = NightOutline,
    outlineVariant = NightOutlineVariant,

    error = NightClay,
    onError = NightEspresso,
    errorContainer = NightClayTint,
    onErrorContainer = Color(0xFFF4D6CE),

    scrim = Color(0xCC1E1814),
)

@Immutable
data class CoffeeExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val terracotta: Color,
    val terracottaContainer: Color,
    val honey: Color,
    val honeyDeep: Color,
    val mutedText: Color,
    val faintText: Color,
    val warmShadow: Color,
)

val CoffeeLightExtendedColors = CoffeeExtendedColors(
    success = Sage,
    onSuccess = WarmWhite,
    successContainer = SageTint,
    onSuccessContainer = Color(0xFF2C3D27),
    terracotta = Terracotta,
    terracottaContainer = TerracottaTint,
    honey = Honey,
    honeyDeep = HoneyDeep,
    mutedText = Mocha,
    faintText = MochaSoft,
    warmShadow = Color(0x1A6E4A2A),
)

val CoffeeDarkExtendedColors = CoffeeExtendedColors(
    success = NightSage,
    onSuccess = NightEspresso,
    successContainer = NightSageTint,
    onSuccessContainer = Color(0xFFDDE7D6),
    terracotta = NightTerracotta,
    terracottaContainer = NightTerracottaTint,
    honey = NightHoney,
    honeyDeep = NightHoneyDeep,
    mutedText = NightOnSurfaceVariant,
    faintText = NightOnSurfaceFaint,
    warmShadow = Color(0x40000000),
)
