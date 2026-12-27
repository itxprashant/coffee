package com.coffee.app.features.reading

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.coffee.app.core.newId
import com.coffee.app.core.nowMillis
import com.coffee.app.db.CoffeeDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.coffee.app.db.ReadingItem as DbReadingItem

class ReadingRepository(
    private val db: CoffeeDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries get() = db.readingItemQueries

    fun observeAll(): Flow<List<ReadingEntry>> =
        queries.selectAll().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toDomain() } }

    fun observeCurrentlyReading(): Flow<ReadingEntry?> =
        queries.firstReading().asFlow().mapToList(dispatcher).map { it.firstOrNull()?.toDomain() }

    fun count(): Flow<Long> =
        queries.countAll().asFlow().mapToList(dispatcher).map { it.firstOrNull() ?: 0L }

    fun add(type: ReadingType, title: String, authorOrUrl: String, notes: String, status: ReadingStatus) {
        val now = nowMillis()
        queries.upsert(
            id = newId(),
            type = type.name,
            title = title,
            authorOrUrl = authorOrUrl,
            status = status.name,
            notes = notes,
            addedAt = now,
            updatedAt = now,
        )
    }

    fun updateStatus(entry: ReadingEntry, status: ReadingStatus) {
        queries.upsert(
            id = entry.id,
            type = entry.type.name,
            title = entry.title,
            authorOrUrl = entry.authorOrUrl,
            status = status.name,
            notes = entry.notes,
            addedAt = entry.addedAt,
            updatedAt = nowMillis(),
        )
    }

    fun delete(id: String) = queries.deleteById(id)
}

private fun DbReadingItem.toDomain(): ReadingEntry = ReadingEntry(
    id = id,
    type = ReadingType.entries.firstOrNull { it.name == type } ?: ReadingType.LINK,
    title = title,
    authorOrUrl = authorOrUrl,
    status = ReadingStatus.entries.firstOrNull { it.name == status } ?: ReadingStatus.TO_READ,
    notes = notes,
    addedAt = addedAt,
    updatedAt = updatedAt,
)
