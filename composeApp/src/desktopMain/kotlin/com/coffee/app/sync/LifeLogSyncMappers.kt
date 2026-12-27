package com.coffee.app.sync

import com.coffee.app.design.components.Mood
import com.coffee.app.features.diary.JournalEntry
import com.coffee.app.features.diary.LogEntryType

fun JournalEntry.toDto(): LifeLogEntryDto = LifeLogEntryDto(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    entryDate = entryDate,
    title = title,
    body = body,
    mood = mood?.name,
    tags = tags.joinToString(","),
    entryType = entryType.name,
)

fun LifeLogEntryDto.toDomain(): JournalEntry = JournalEntry(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    entryDate = entryDate,
    title = title,
    body = body,
    mood = mood?.let { name -> Mood.entries.firstOrNull { it.name == name } },
    tags = if (tags.isBlank()) emptyList() else tags.split(",").filter { it.isNotBlank() },
    entryType = LogEntryType.fromName(entryType),
    syncedAt = updatedAt,
)
