package com.coffee.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.module.ModuleManager
import com.coffee.app.module.ModuleStorageAccess

@Composable
actual fun rememberCoffeeAppState(database: CoffeeDatabase): CoffeeAppState {
    val context = LocalContext.current.applicationContext
    val manager = remember(context, database) { ModuleManager(context, database) }
    val registry by manager.registry.collectAsState()
    val moduleStore by manager.moduleStore.state.collectAsState()
    val sync = manager.lifeLogSyncController

    LaunchedEffect(sync) {
        sync.syncNow(fullPull = true)
    }

    LaunchedEffect(manager.moduleStore) {
        manager.moduleStore.refreshCatalog()
    }

    return CoffeeAppState(
        registry = registry,
        habitRepository = manager.habitRepo,
        diaryRepository = manager.diaryRepo,
        lifeLogSync = sync,
        todoRepository = manager.todoRepo,
        readingRepository = manager.readingRepo,
        quotesRepository = manager.quotesRepo,
        modulesPath = manager.modulesPath,
        moduleStore = moduleStore,
        onReloadModules = { manager.reload() },
        onRefreshModuleStore = { manager.moduleStore.refreshCatalog() },
        onInstallModule = { moduleId -> manager.moduleStore.install(moduleId) },
        onUninstallModule = { moduleId -> manager.moduleStore.uninstall(moduleId) },
        isModuleInstalled = { moduleId -> manager.moduleStore.isInstalled(moduleId) },
        onRequestStorageAccess = { ModuleStorageAccess.openAccessSettings(context) },
    )
}
