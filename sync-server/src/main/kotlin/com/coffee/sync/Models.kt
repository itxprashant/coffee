package com.coffee.sync

import kotlinx.serialization.Serializable

@Serializable
data class LifeLogEntryDto(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val entryDate: String,
    val title: String = "",
    val body: String = "",
    val mood: String? = null,
    val tags: String = "",
    val entryType: String = "NOTE",
)

@Serializable
data class PushRequest(
    val entries: List<LifeLogEntryDto>,
)

@Serializable
data class PullResponse(
    val entries: List<LifeLogEntryDto>,
)

@Serializable
data class PushResponse(
    val accepted: Int,
    val skipped: Int,
)

@Serializable
data class ErrorResponse(
    val error: String,
)

@Serializable
data class HabitDto(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val name: String,
    val scheduleType: String = "DAILY",
    val scheduleDays: String = "",
    val sortOrder: Int = 0,
)

@Serializable
data class HabitPushRequest(
    val habits: List<HabitDto>,
)

@Serializable
data class HabitPullResponse(
    val habits: List<HabitDto>,
)

@Serializable
data class HabitCompletionDto(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val habitId: String,
    val completionDate: String,
)

@Serializable
data class HabitCompletionPushRequest(
    val completions: List<HabitCompletionDto>,
)

@Serializable
data class HabitCompletionPullResponse(
    val completions: List<HabitCompletionDto>,
)
