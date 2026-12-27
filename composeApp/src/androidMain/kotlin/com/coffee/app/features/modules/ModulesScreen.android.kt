package com.coffee.app.features.modules

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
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
import com.coffee.app.module.ModuleSource
import com.coffee.app.module.ModuleStorageAccess
import com.coffee.app.module.ModuleStoreUiState
import com.coffee.app.module.catalogAccentColor
import com.coffee.app.module.toColor
import kotlinx.coroutines.launch

@Composable
actual fun ModulesScreen(state: CoffeeAppState, onOpenModule: (String) -> Unit) {
    var showStore by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = showStore) { showStore = false }

    if (showStore) {
        ModuleStoreScreen(
            state = state,
            onBack = { showStore = false },
            onOpenModule = onOpenModule,
        )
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
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val installed = state.registry.dynamicModules

    val readPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val result = state.onReloadModules()
            scope.launch { snackbar.showSnackbar(result.message) }
        } else {
            scope.launch { snackbar.showSnackbar("Storage permission denied") }
        }
    }

    fun performReload() {
        if (!ModuleStorageAccess.hasAccess(context)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                state.onRequestStorageAccess()
            } else {
                readPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        val result = state.onReloadModules()
        scope.launch { snackbar.showSnackbar(result.message) }
    }

    LaunchedEffect(Unit) {
        state.onReloadModules()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            CoffeeTopBar(
                title = "Modules",
                subtitle = "Installed extensions",
                actions = {
                    IconButton(onClick = onOpenStore) {
                        Icon(Icons.Rounded.Storefront, contentDescription = "Open store")
                    }
                    IconButton(onClick = { performReload() }) {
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
                        EmptyExtensionsCard(
                            onOpenStore = onOpenStore,
                            modulesPath = state.modulesPath,
                            onGrantAccess = { performReload() },
                            modifier = Modifier.padding(horizontal = CoffeeSpacing.screenHorizontal),
                        )
                    }
                }
                itemsIndexed(installed, key = { _, m -> m.manifest.id }) { index, module ->
                    ModuleListRow(
                        module = module,
                        showDivider = index < installed.lastIndex,
                        onClick = { onOpenModule(module.manifest.id) },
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

    LaunchedEffect(Unit) {
        state.onRefreshModuleStore()
    }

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
                    IconButton(onClick = {
                        scope.launch { state.onRefreshModuleStore() }
                    }) {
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
                        Text(
                            error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                val entries = store.catalog?.modules.orEmpty()
                if (entries.isEmpty() && !store.loading) {
                    item {
                        CoffeeCard(
                            modifier = Modifier.fillMaxWidth(),
                            container = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text(
                                "No modules in the store yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                itemsIndexed(entries, key = { _, e -> e.id }) { _, entry ->
                    StoreModuleCard(
                        entry = entry,
                        installed = state.isModuleInstalled(entry.id),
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
    modifier: Modifier = Modifier,
) {
    val accent = catalogAccentColor(entry.accent).toColor()
    CoffeeCard(
        modifier = modifier.fillMaxWidth(),
        container = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(CoffeeRadius.sm),
                color = accent.copy(alpha = 0.14f),
            ) {
                Icon(
                    Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    entry.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    "v${entry.version} · ${formatBytes(entry.dexSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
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

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

@Composable
private fun EmptyExtensionsCard(
    onOpenStore: () -> Unit,
    modulesPath: String,
    onGrantAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val needsAccess = !ModuleStorageAccess.hasAccess(context)

    CoffeeCard(
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        container = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Text(
            "No extensions installed",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "Open the store to browse and install modules.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        CoffeePrimaryButton(
            text = "Open store",
            onClick = onOpenStore,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (needsAccess) {
            Text(
                "Manual sideloads need All files access.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            TextButton(onClick = onGrantAccess) {
                Text("Grant storage access")
            }
            Text(
                modulesPath.ifBlank { "/sdcard/coffee_modules" },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun ModuleListRow(
    module: FeatureModule,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val accent = module.manifest.accent.toColor()
    CoffeeListRow(
        onClick = onClick,
        showDivider = showDivider,
        leading = {
            Surface(
                shape = RoundedCornerShape(CoffeeRadius.sm),
                color = accent.copy(alpha = 0.14f),
            ) {
                Icon(
                    module.manifest.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(18.dp),
                )
            }
        },
    ) {
        Text(
            module.manifest.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            module.manifest.tagline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
