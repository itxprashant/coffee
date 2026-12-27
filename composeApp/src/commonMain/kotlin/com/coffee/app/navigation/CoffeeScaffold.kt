package com.coffee.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.core.CoffeeAppState
import com.coffee.app.core.PlatformBackHandler
import com.coffee.app.core.ThemeModeState
import com.coffee.app.features.home.HomeScreen
import com.coffee.app.features.modules.ModulesScreen

@Composable
fun CoffeeScaffold(
    state: CoffeeAppState,
    initialModuleId: String? = null,
    themeMode: ThemeModeState? = null,
) {
    val nav = remember { CoffeeNav() }

    LaunchedEffect(initialModuleId) {
        if (initialModuleId != null) {
            nav.openModule(initialModuleId)
        }
    }

    PlatformBackHandler(enabled = nav.hasOverlay) { nav.back() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!nav.hasOverlay) {
                CoffeeBottomBar(selected = nav.tab, onSelect = { nav.selectTab(it) })
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)

        if (nav.hasOverlay) {
            val moduleId = nav.moduleStack.last()
            val module = state.registry.byId(moduleId)
            Box(contentModifier) {
                module?.Screen()
            }
        } else {
            Box(contentModifier) {
                when (nav.tab) {
                    Tab.HOME -> HomeScreen(
                        state = state,
                        onOpenModule = { nav.openModule(it) },
                        themeMode = themeMode,
                    )
                    Tab.MODULES -> ModulesScreen(
                        state = state,
                        onOpenModule = { nav.openModule(it) },
                    )
                    else -> {
                        val module = nav.tab.moduleId?.let { state.registry.byId(it) }
                        module?.Screen()
                    }
                }
            }
        }
    }
}

@Composable
private fun CoffeeBottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
    ) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
