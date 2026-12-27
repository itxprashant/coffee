package com.coffee.app.features.diary

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.coffee.app.core.newId
import com.coffee.app.core.nowMillis
import com.coffee.app.core.todayDate
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.design.components.Mood
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.coffee.app.db.DiaryEntry as DbDiaryEntry

class DiaryRepository(
    private val db: CoffeeDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries get() = db.diaryEntryQueries

    fun observeEntries(): Flow<List<JournalEntry>> =
        queries.selectAll()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeFiltered(filter: LifeLogFilter): Flow<List<JournalEntry>> =
        observeEntries()
            .map { entries -> entries.filterBy(filter) }
            .distinctUntilChanged()

    fun observeLatest(): Flow<JournalEntry?> =
        observeEntries().map { entries -> entries.maxByOrNull { it.createdAt } }

    fun observeDistinctTags(): Flow<List<String>> =
        observeEntries()
            .map { entries ->
                entries.flatMap { it.tags }
                    .distinct()
                    .sorted()
            }
            .distinctUntilChanged()

    fun count(): Flow<Long> =
        queries.countAll().asFlow().mapToList(dispatcher).map { it.firstOrNull() ?: 0L }

    suspend fun get(id: String): JournalEntry? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()?.takeIf { it.deletedAt == null }
    }

    suspend fun getRaw(id: String): JournalEntry? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    suspend fun save(entry: JournalEntry) = withContext(dispatcher) {
        val existing = queries.selectById(entry.id).executeAsOneOrNull()
        queries.upsert(
            id = entry.id,
            createdAt = entry.createdAt,
            updatedAt = nowMillis(),
            entryDate = entry.entryDate,
            title = entry.title,
            body = entry.body,
            mood = entry.mood?.name,
            tags = entry.tags.joinToString(","),
            entryType = entry.entryType.name,
            deletedAt = null,
            syncedAt = existing?.syncedAt,
        )
    }

    suspend fun quickLog(
        body: String,
        type: LogEntryType = LogEntryType.NOTE,
        tags: List<String> = emptyList(),
    ) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return
        save(newJournalEntry(entryType = type, tags = tags).copy(body = trimmed))
    }

    suspend fun delete(id: String) = withContext(dispatcher) {
        deleteMany(listOf(id))
    }

    suspend fun deleteMany(ids: Collection<String>) = withContext(dispatcher) {
        if (ids.isEmpty()) return@withContext
        val now = nowMillis()
        ids.forEach { id ->
            val existing = queries.selectById(id).executeAsOneOrNull() ?: return@forEach
            queries.upsert(
                id = existing.id,
                createdAt = existing.createdAt,
                updatedAt = now,
                entryDate = existing.entryDate,
                title = existing.title,
                body = existing.body,
                mood = existing.mood,
                tags = existing.tags,
                entryType = existing.entryType,
                deletedAt = now,
                syncedAt = existing.syncedAt,
            )
        }
    }

    suspend fun activeCount(): Long = withContext(dispatcher) {
        queries.countAll().executeAsOne()
    }

    suspend fun pendingForSync(): List<JournalEntry> = withContext(dispatcher) {
        queries.selectPendingSync().executeAsList().map { it.toDomain() }
    }

    suspend fun applyRemote(entry: JournalEntry) = withContext(dispatcher) {
        val local = queries.selectById(entry.id).executeAsOneOrNull()
        if (local != null && local.updatedAt > entry.updatedAt) return@withContext
        queries.upsert(
            id = entry.id,
            createdAt = entry.createdAt,
            updatedAt = entry.updatedAt,
            entryDate = entry.entryDate,
            title = entry.title,
            body = entry.body,
            mood = entry.mood?.name,
            tags = entry.tags.joinToString(","),
            entryType = entry.entryType.name,
            deletedAt = entry.deletedAt,
            syncedAt = entry.updatedAt,
        )
    }

    suspend fun markSynced(ids: Collection<String>) = withContext(dispatcher) {
        ids.forEach { queries.markSynced(it) }
    }
}

fun newJournalEntry(
    entryType: LogEntryType = LogEntryType.NOTE,
    tags: List<String> = emptyList(),
    entryDate: String = todayDate().toString(),
): JournalEntry {
    val now = nowMillis()
    return JournalEntry(
        id = newId(),
        createdAt = now,
        updatedAt = now,
        entryDate = entryDate,
        title = "",
        body = "",
        mood = null,
        tags = tags,
        entryType = entryType,
    )
}

private fun List<JournalEntry>.filterBy(filter: LifeLogFilter): List<JournalEntry> {
    val start = filter.dateRange.startDate()?.toString()
    val end = filter.dateRange.endDate()?.toString()
    return filter { entry ->
        val dateOk = when {
            start == null && end == null -> true
            start != null && end != null -> entry.entryDate in start..end
            else -> true
        }
        val typeOk = filter.entryType == null || entry.entryType == filter.entryType
        val tagOk = filter.tag.isNullOrBlank() ||
            entry.tags.any { it.equals(filter.tag, ignoreCase = true) }
        dateOk && typeOk && tagOk
    }
}

private fun DbDiaryEntry.toDomain(): JournalEntry = JournalEntry(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    entryDate = entryDate,
    title = title,
    body = body,
    mood = mood?.let { name -> Mood.entries.firstOrNull { it.name == name } },
    tags = if (tags.isBlank()) emptyList() else tags.split(",").filter { it.isNotBlank() },
    entryType = LogEntryType.fromName(entryType),
    deletedAt = deletedAt,
    syncedAt = syncedAt,
)
