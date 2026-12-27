package com.coffee.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.coffee.app.core.rememberCoffeeAppState
import com.coffee.app.core.rememberModuleHost
import com.coffee.app.core.rememberThemeMode
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.design.CoffeeAppTheme
import com.coffee.app.module.LocalModuleHost
import com.coffee.app.navigation.CoffeeScaffold

@Composable
fun App(database: CoffeeDatabase, openModuleId: String? = null) {
    val state = rememberCoffeeAppState(database)
    val themeMode = rememberThemeMode()
    val moduleHost = rememberModuleHost()
    CoffeeAppTheme(darkTheme = themeMode.isDark) {
        CompositionLocalProvider(LocalModuleHost provides moduleHost) {
            CoffeeScaffold(
                state = state,
                initialModuleId = openModuleId,
                themeMode = themeMode,
            )
        }
    }
}
