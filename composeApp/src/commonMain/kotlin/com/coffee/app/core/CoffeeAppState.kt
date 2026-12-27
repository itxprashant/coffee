package com.coffee.app.core

import com.coffee.app.features.diary.DiaryRepository
import com.coffee.app.features.diary.LifeLogSyncController
import com.coffee.app.features.habits.HabitRepository
import com.coffee.app.features.quotes.QuotesRepository
import com.coffee.app.features.reading.ReadingRepository
import com.coffee.app.features.todo.TodoRepository
import com.coffee.app.module.ModuleRegistry
import com.coffee.app.module.ModuleStoreUiState

data class CoffeeAppState(
    val registry: ModuleRegistry,
    val habitRepository: HabitRepository,
    val diaryRepository: DiaryRepository,
    val lifeLogSync: LifeLogSyncController,
    val todoRepository: TodoRepository,
    val readingRepository: ReadingRepository,
    val quotesRepository: QuotesRepository,
    val modulesPath: String = "",
    val moduleStore: ModuleStoreUiState = ModuleStoreUiState(),
    val onReloadModules: () -> ModuleReloadResult = { ModuleReloadResult(0, 0, "") },
    val onRefreshModuleStore: suspend () -> Unit = {},
    val onInstallModule: suspend (String) -> Result<Unit> = { Result.success(Unit) },
    val onUninstallModule: suspend (String) -> Result<Unit> = { Result.success(Unit) },
    val onImportModule: suspend () -> Result<String> = {
        Result.failure(UnsupportedOperationException("Import is not supported on this platform"))
    },
    val isModuleInstalled: (String) -> Boolean = { false },
    val onRequestStorageAccess: () -> Unit = {},
)
