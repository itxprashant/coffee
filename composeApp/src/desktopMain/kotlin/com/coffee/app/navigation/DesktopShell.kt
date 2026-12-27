package com.coffee.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.coffee.app.core.CoffeeAppState
import com.coffee.app.core.ThemeModeState
import com.coffee.app.core.createDatabase
import com.coffee.app.core.DatabaseDriverFactory
import com.coffee.app.core.rememberCoffeeAppState
import com.coffee.app.core.rememberModuleHost
import com.coffee.app.core.rememberThemeMode
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeAppTheme
import com.coffee.app.features.home.HomeScreen
import com.coffee.app.features.modules.ModulesScreen
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.LocalModuleHost
import com.coffee.app.module.toColor

private sealed interface DesktopRoute {
    data object Home : DesktopRoute
    data object Modules : DesktopRoute
    data class Module(val id: String) : DesktopRoute
}

private val SidebarWidth = 248.dp
private val ContentMaxWidth = 880.dp

@Composable
fun DesktopApp(database: CoffeeDatabase, awtWindow: java.awt.Window? = null) {
    val state = rememberCoffeeAppState(database)
    val themeMode = rememberThemeMode()
    val moduleHost = rememberModuleHost()
    CoffeeAppTheme(
        darkTheme = themeMode.isDark,
    ) {
        val background = MaterialTheme.colorScheme.background
        if (awtWindow != null) {
            SideEffect {
                awtWindow.background = java.awt.Color(background.toArgb())
            }
        }
        CompositionLocalProvider(LocalModuleHost provides moduleHost) {
            DesktopShell(state = state, themeMode = themeMode)
        }
    }
}

@Composable
fun rememberDesktopDatabase(): CoffeeDatabase =
    remember { createDatabase(DatabaseDriverFactory()) }

@Composable
private fun DesktopShell(state: CoffeeAppState, themeMode: ThemeModeState) {
    var route by remember { mutableStateOf<DesktopRoute>(DesktopRoute.Home) }
    val builtinModules = state.registry.builtinModules
    val dynamicModules = state.registry.dynamicModules

    fun openModule(id: String) {
        route = DesktopRoute.Module(id)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(Modifier.fillMaxSize()) {
            Sidebar(
                route = route,
                builtinModules = builtinModules,
                dynamicModules = dynamicModules,
                onHome = { route = DesktopRoute.Home },
                onBuiltin = { id -> route = DesktopRoute.Module(id) },
                onDynamic = { id -> route = DesktopRoute.Module(id) },
                onModules = { route = DesktopRoute.Modules },
                themeMode = themeMode,
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth(),
                ) {
                    when (val current = route) {
                        DesktopRoute.Home -> HomeScreen(
                            state = state,
                            onOpenModule = ::openModule,
                            themeMode = null,
                        )
                        DesktopRoute.Modules -> ModulesScreen(
                            state = state,
                            onOpenModule = ::openModule,
                        )
                        is DesktopRoute.Module -> {
                            state.registry.byId(current.id)?.Screen()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sidebar(
    route: DesktopRoute,
    builtinModules: List<FeatureModule>,
    dynamicModules: List<FeatureModule>,
    onHome: () -> Unit,
    onBuiltin: (String) -> Unit,
    onDynamic: (String) -> Unit,
    onModules: () -> Unit,
    themeMode: ThemeModeState,
) {
    Surface(
        modifier = Modifier.fillMaxHeight().width(SidebarWidth),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.fillMaxHeight().padding(horizontal = 16.dp)) {
            Column(Modifier.padding(start = 8.dp, top = 28.dp, bottom = 24.dp)) {
                Text(
                    "Coffee",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "your warm corner",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            NavItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = route is DesktopRoute.Home,
                onClick = onHome,
            )
            Spacer(Modifier.padding(top = 4.dp))

            builtinModules.forEach { module ->
                NavItem(
                    label = module.manifest.title,
                    icon = module.manifest.icon,
                    selected = route is DesktopRoute.Module && route.id == module.manifest.id,
                    onClick = { onBuiltin(module.manifest.id) },
                )
                Spacer(Modifier.padding(top = 4.dp))
            }

            dynamicModules.forEach { module ->
                val accent = module.manifest.accent.toColor()
                NavItem(
                    label = module.manifest.title,
                    icon = module.manifest.icon,
                    selected = route is DesktopRoute.Module && route.id == module.manifest.id,
                    onClick = { onDynamic(module.manifest.id) },
                    iconTint = accent,
                )
                Spacer(Modifier.padding(top = 4.dp))
            }

            NavItem(
                label = "Modules",
                icon = Icons.Rounded.GridView,
                selected = route is DesktopRoute.Modules,
                onClick = onModules,
            )

            Spacer(Modifier.weight(1f))

            ThemeToggle(themeMode = themeMode)
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    iconTint: Color? = null,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "navContainer",
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(CoffeeRadius.lg),
        color = container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint ?: contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun ThemeToggle(themeMode: ThemeModeState) {
    Surface(
        onClick = themeMode.toggle,
        shape = RoundedCornerShape(CoffeeRadius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = if (themeMode.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                if (themeMode.isDark) "Light theme" else "Dark theme",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
