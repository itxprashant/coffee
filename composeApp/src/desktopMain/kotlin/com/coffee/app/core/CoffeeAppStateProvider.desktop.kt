package com.coffee.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.module.DesktopModuleManager
@Composable
actual fun rememberCoffeeAppState(database: CoffeeDatabase): CoffeeAppState {
    val manager = remember(database) { DesktopModuleManager(database) }
    val registry by manager.registry.collectAsState()
    val moduleStore by manager.moduleStore.state.collectAsState()

    LaunchedEffect(manager.lifeLogSyncController) {
        manager.lifeLogSyncController.syncNow(fullPull = true)
    }

    LaunchedEffect(manager.moduleStore) {
        manager.moduleStore.refreshCatalog()
    }

    return CoffeeAppState(
        registry = registry,
        habitRepository = manager.habitRepo,
        diaryRepository = manager.diaryRepo,
        lifeLogSync = manager.lifeLogSyncController,
        todoRepository = manager.todoRepo,
        readingRepository = manager.readingRepo,
        quotesRepository = manager.quotesRepo,
        modulesPath = manager.modulesPath,
        moduleStore = moduleStore,
        onReloadModules = { manager.reload() },
        onRefreshModuleStore = { manager.moduleStore.refreshCatalog() },
        onInstallModule = { moduleId -> manager.moduleStore.install(moduleId) },
        onUninstallModule = { moduleId -> manager.moduleStore.uninstall(moduleId) },
        onImportModule = { manager.importModule() },
        isModuleInstalled = { moduleId -> manager.moduleStore.isInstalled(moduleId) },
    )
}
