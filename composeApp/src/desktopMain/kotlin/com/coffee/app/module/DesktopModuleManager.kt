package com.coffee.app.module

import com.coffee.app.core.ModuleReloadResult
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.features.diary.DesktopLifeLogSyncController
import com.coffee.app.features.diary.DiaryModule
import com.coffee.app.features.diary.DiaryRepository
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
import java.io.File

class DesktopModuleManager(
    database: CoffeeDatabase,
) {
    private val loader = DesktopModuleLoader()
    private val importer = DesktopModuleImporter(loader.modulesDirectory())
    private val habitRepository = HabitRepository(database)
    private val diaryRepository = DiaryRepository(database)
    private val lifeLogSync = DesktopLifeLogSyncController(diaryRepository, habitRepository)
    private val todoRepository = TodoRepository(database)
    private val readingRepository = ReadingRepository(database)
    private val quotesRepository = QuotesRepository(database)

    private val builtinModules: List<FeatureModule> = listOf(
        TodoModule(todoRepository),
        DiaryModule(diaryRepository, lifeLogSync),
        HabitsModule(habitRepository, lifeLogSync),
        ReadingModule(readingRepository),
        QuotesModule(quotesRepository),
    )

    private val _registry = MutableStateFlow(buildRegistry(emptyList()))
    val registry: StateFlow<ModuleRegistry> = _registry.asStateFlow()

    val moduleStore: DesktopModuleStoreController = DesktopModuleStoreController(
        onInstalled = { reload() },
    )

    val modulesPath: String get() = loader.modulesDirectory().absolutePath

    val habitRepo: HabitRepository get() = habitRepository
    val diaryRepo: DiaryRepository get() = diaryRepository
    val lifeLogSyncController get() = lifeLogSync
    val todoRepo: TodoRepository get() = todoRepository
    val readingRepo: ReadingRepository get() = readingRepository
    val quotesRepo: QuotesRepository get() = quotesRepository

    init {
        reload()
    }

    fun reload(): ModuleReloadResult {
        val dynamic = loader.loadAll()
        _registry.value = buildRegistry(dynamic)

        val message = when {
            dynamic.isNotEmpty() -> "Loaded ${dynamic.size} module(s)."
            loader.lastDiagnostics.foldersFound > 0 ->
                "Found module folders but none loaded. Check module.jar and manifest.json."
            loader.lastDiagnostics.errors.isNotEmpty() ->
                loader.lastDiagnostics.errors.joinToString("\n")
            else -> "No modules installed. Import a module or browse the store."
        }

        return ModuleReloadResult(
            dynamicCount = dynamic.size,
            foldersFound = loader.lastDiagnostics.foldersFound,
            message = message,
        )
    }

    suspend fun importModule(): Result<String> = runCatching {
        val source = importer.pickSource() ?: error("Import cancelled")
        importModuleFrom(source).getOrThrow()
    }

    fun importModuleFrom(source: File): Result<String> =
        importer.importFrom(source).onSuccess { reload() }

    private fun buildRegistry(dynamic: List<FeatureModule>): ModuleRegistry =
        ModuleRegistry(builtin = builtinModules, dynamic = dynamic)
}
