package com.coffee.app.module

import android.content.Context
import com.coffee.app.core.ModuleReloadResult
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.features.diary.DiaryModule
import com.coffee.app.features.diary.DiaryRepository
import com.coffee.app.features.diary.AndroidLifeLogSyncController
import com.coffee.app.features.diary.LifeLogSyncController
import com.coffee.app.features.habits.HabitRepository
import com.coffee.app.features.habits.HabitsModule
import com.coffee.app.features.quotes.QuotesModule
import com.coffee.app.features.quotes.QuotesRepository
import com.coffee.app.features.reading.ReadingModule
import com.coffee.app.features.reading.ReadingRepository
import com.coffee.app.features.todo.TodoModule
import com.coffee.app.features.todo.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ModuleManager(
    private val appContext: Context,
    database: CoffeeDatabase,
) {
    private val loader = AndroidModuleLoader(appContext.applicationContext)

    private val habitRepository = HabitRepository(database)
    private val diaryRepository = DiaryRepository(database)
    private val lifeLogSync: LifeLogSyncController =
        AndroidLifeLogSyncController(appContext.applicationContext, diaryRepository, habitRepository)
    private val todoRepository = TodoRepository(database)
    private val readingRepository = ReadingRepository(database)
    private val quotesRepository = QuotesRepository(database)

    val habitRepo: HabitRepository get() = habitRepository
    val diaryRepo: DiaryRepository get() = diaryRepository
    val lifeLogSyncController: LifeLogSyncController get() = lifeLogSync
    val todoRepo: TodoRepository get() = todoRepository
    val readingRepo: ReadingRepository get() = readingRepository
    val quotesRepo: QuotesRepository get() = quotesRepository

    private val builtinModules: List<FeatureModule> = listOf(
        TodoModule(todoRepository),
        DiaryModule(diaryRepository, lifeLogSync),
        HabitsModule(habitRepository, lifeLogSync),
        ReadingModule(readingRepository),
        QuotesModule(quotesRepository),
    )

    private val _registry = MutableStateFlow(buildRegistry(emptyList()))
    val registry: StateFlow<ModuleRegistry> = _registry.asStateFlow()

    val moduleStore: AndroidModuleStoreController = AndroidModuleStoreController(
        appContext = appContext.applicationContext,
        onInstalled = { reload() },
    )

    val modulesPath: String get() = loader.modulesDirectory().absolutePath

    init {
        lifeLogSync.scheduleBackgroundSync()
        reload()
    }

    fun reload(): ModuleReloadResult {
        val dynamic = loader.loadAll()
        _registry.value = buildRegistry(dynamic)
        val diag = loader.lastDiagnostics

        val sdcardUnreadable = !ModuleStorageAccess.hasAccess(appContext) &&
            loader.sideloadDirectory().exists()

        val message = when {
            diag.loadedCount > 0 -> "Loaded ${diag.loadedCount} module(s)."
            diag.errors.isNotEmpty() -> diag.errors.first()
            diag.foldersFound > 0 -> "Found ${diag.foldersFound} folder(s) but none loaded. Check module.dex and manifest.json."
            sdcardUnreadable -> "No store modules yet. Sideloaded modules need All files access."
            else -> "No dynamic modules installed yet."
        }

        return ModuleReloadResult(
            dynamicCount = diag.loadedCount,
            foldersFound = diag.foldersFound,
            message = message,
            needsStorageAccess = sdcardUnreadable,
        )
    }

    private fun buildRegistry(dynamic: List<FeatureModule>): ModuleRegistry =
        ModuleRegistry(builtin = builtinModules, dynamic = dynamic)
}
