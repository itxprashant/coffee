package com.coffee.app.features.diary

import com.coffee.app.design.components.Mood

data class JournalEntry(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val entryDate: String,
    val title: String,
    val body: String,
    val mood: Mood?,
    val tags: List<String>,
    val entryType: LogEntryType,
    val deletedAt: Long? = null,
    val syncedAt: Long? = null,
)
