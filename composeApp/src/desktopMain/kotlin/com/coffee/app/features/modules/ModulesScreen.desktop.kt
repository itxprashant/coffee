package com.coffee.app.features.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coffee.app.core.CoffeeAppState
import com.coffee.app.core.PlatformBackHandler
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.components.CoffeeCard
import com.coffee.app.design.components.CoffeeListRow
import com.coffee.app.design.components.CoffeePrimaryButton
import com.coffee.app.design.components.CoffeeTopBar
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleCatalogEntry
import com.coffee.app.module.catalogAccentColor
import com.coffee.app.module.toColor
import kotlinx.coroutines.launch

@Composable
actual fun ModulesScreen(state: CoffeeAppState, onOpenModule: (String) -> Unit) {
    var showStore by remember { mutableStateOf(false) }
    PlatformBackHandler(enabled = showStore) { showStore = false }

    if (showStore) {
        ModuleStoreScreen(state = state, onBack = { showStore = false }, onOpenModule = onOpenModule)
    } else {
        InstalledModulesScreen(
            state = state,
            onOpenModule = onOpenModule,
            onOpenStore = { showStore = true },
        )
    }
}

@Composable
private fun InstalledModulesScreen(
    state: CoffeeAppState,
    onOpenModule: (String) -> Unit,
    onOpenStore: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val installed = state.registry.dynamicModules

    LaunchedEffect(Unit) { state.onReloadModules() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            CoffeeTopBar(
                title = "Modules",
                subtitle = "Installed extensions",
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            state.onImportModule()
                                .onSuccess { id ->
                                    val title = state.registry.byId(id)?.manifest?.title ?: id
                                    snackbar.showSnackbar("Imported $title")
                                }
                                .onFailure { e ->
                                    if (e.message != "Import cancelled") {
                                        snackbar.showSnackbar(e.message ?: "Import failed")
                                    }
                                }
                        }
                    }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = "Import module")
                    }
                    IconButton(onClick = onOpenStore) {
                        Icon(Icons.Rounded.Storefront, contentDescription = "Open store")
                    }
                    IconButton(onClick = {
                        val result = state.onReloadModules()
                        scope.launch { snackbar.showSnackbar(result.message) }
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload modules")
                    }
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = CoffeeSpacing.screenBottom),
            ) {
                if (installed.isEmpty()) {
                    item {
                        CoffeeCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CoffeeSpacing.screenHorizontal),
                            container = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text("No extensions installed", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Import a module folder or module.jar from your computer, or browse the store.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Row(
                                modifier = Modifier.padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CoffeePrimaryButton(
                                    text = "Import module",
                                    onClick = {
                                        scope.launch {
                                            state.onImportModule()
                                                .onSuccess { id ->
                                                    val title = state.registry.byId(id)?.manifest?.title ?: id
                                                    snackbar.showSnackbar("Imported $title")
                                                }
                                                .onFailure { e ->
                                                    if (e.message != "Import cancelled") {
                                                        snackbar.showSnackbar(e.message ?: "Import failed")
                                                    }
                                                }
                                        }
                                    },
                                )
                                CoffeePrimaryButton(
                                    text = "Open store",
                                    onClick = onOpenStore,
                                )
                            }
                            Text(
                                state.modulesPath.ifBlank { "~/.coffee/coffee_modules" },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                }
                itemsIndexed(installed, key = { _, m -> m.manifest.id }) { index, module ->
                    ModuleListRow(
                        module = module,
                        showDivider = index < installed.lastIndex,
                        onClick = { onOpenModule(module.manifest.id) },
                        onRemove = {
                            scope.launch {
                                state.onUninstallModule(module.manifest.id)
                                    .onSuccess { snackbar.showSnackbar("Removed ${module.manifest.title}") }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Remove failed") }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleStoreScreen(
    state: CoffeeAppState,
    onBack: () -> Unit,
    onOpenModule: (String) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val store = state.moduleStore

    LaunchedEffect(Unit) { state.onRefreshModuleStore() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            CoffeeTopBar(
                title = "Store",
                subtitle = "Browse and install extensions",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { scope.launch { state.onRefreshModuleStore() } }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh store")
                    }
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CoffeeSpacing.screenHorizontal,
                    end = CoffeeSpacing.screenHorizontal,
                    bottom = CoffeeSpacing.screenBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (store.loading && store.catalog == null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                        }
                    }
                }
                store.error?.let { error ->
                    item {
                        Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                val entries = store.catalog?.modules.orEmpty()
                itemsIndexed(entries, key = { _, e -> e.id }) { _, entry ->
                    StoreModuleCard(
                        entry = entry,
                        installed = state.isModuleInstalled(entry.id) || state.registry.byId(entry.id) != null,
                        installing = store.installingId == entry.id,
                        onInstall = {
                            scope.launch {
                                state.onInstallModule(entry.id)
                                    .onSuccess { snackbar.showSnackbar("Installed ${entry.title}") }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Install failed") }
                            }
                        },
                        onUninstall = {
                            scope.launch {
                                state.onUninstallModule(entry.id)
                                    .onSuccess { snackbar.showSnackbar("Removed ${entry.title}") }
                                    .onFailure { snackbar.showSnackbar(it.message ?: "Remove failed") }
                            }
                        },
                        onOpen = { onOpenModule(entry.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreModuleCard(
    entry: ModuleCatalogEntry,
    installed: Boolean,
    installing: Boolean,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onOpen: () -> Unit,
) {
    val accent = catalogAccentColor(entry.accent).toColor()
    CoffeeCard(
        modifier = Modifier.fillMaxWidth(),
        container = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = RoundedCornerShape(CoffeeRadius.sm), color = accent.copy(alpha = 0.14f)) {
                Icon(
                    Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                Text(
                    entry.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                installing -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                installed -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpen) { Text("Open") }
                    TextButton(onClick = onUninstall) { Text("Remove") }
                }
                else -> CoffeePrimaryButton(text = "Install", onClick = onInstall)
            }
        }
    }
}

@Composable
private fun ModuleListRow(
    module: FeatureModule,
    showDivider: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val accent = module.manifest.accent.toColor()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoffeeListRow(
            onClick = onClick,
            showDivider = showDivider,
            modifier = Modifier.weight(1f),
            leading = {
                Surface(shape = RoundedCornerShape(CoffeeRadius.sm), color = accent.copy(alpha = 0.14f)) {
                    Icon(
                        module.manifest.icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
            },
        ) {
            Text(module.manifest.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Text(
                module.manifest.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        TextButton(
            onClick = onRemove,
            modifier = Modifier.padding(end = CoffeeSpacing.screenHorizontal),
        ) {
            Text("Remove")
        }
    }
}
