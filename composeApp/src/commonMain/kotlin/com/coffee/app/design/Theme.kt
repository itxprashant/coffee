package com.coffee.app.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalCoffeeColors = staticCompositionLocalOf { CoffeeLightExtendedColors }

/** Shared app theme — Tokyo Night dark palette on all platforms. */
@Composable
fun CoffeeAppTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    CoffeeTheme(
        darkTheme = darkTheme,
        darkColorScheme = CoffeeTokyoNightColorScheme,
        darkExtendedColors = CoffeeTokyoNightExtendedColors,
        content = content,
    )
}

@Composable
fun CoffeeTheme(
    darkTheme: Boolean = false,
    darkColorScheme: ColorScheme? = null,
    darkExtendedColors: CoffeeExtendedColors? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        darkTheme && darkColorScheme != null -> darkColorScheme
        darkTheme -> CoffeeDarkColorScheme
        else -> CoffeeLightColorScheme
    }
    val extendedColors = when {
        darkTheme && darkExtendedColors != null -> darkExtendedColors
        darkTheme -> CoffeeDarkExtendedColors
        else -> CoffeeLightExtendedColors
    }

    ConfigureSystemBars(darkTheme)

    CompositionLocalProvider(LocalCoffeeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = coffeeTypography(),
            shapes = CoffeeShapes,
            content = content,
        )
    }
}

@Composable
expect fun ConfigureSystemBars(darkTheme: Boolean)

object CoffeeTheme {
    val colors: CoffeeExtendedColors
        @Composable
        get() = LocalCoffeeColors.current
}
