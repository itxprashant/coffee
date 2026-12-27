package com.coffee.app.sync

import com.coffee.app.features.habits.Habit
import com.coffee.app.features.habits.HabitCompletion
import com.coffee.app.features.habits.HabitScheduleType
import com.coffee.app.features.habits.formatScheduleDays
import com.coffee.app.features.habits.parseScheduleDays

fun Habit.toDto(): HabitDto = HabitDto(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    name = name,
    scheduleType = scheduleType.name,
    scheduleDays = formatScheduleDays(scheduleDays),
    sortOrder = sortOrder,
)

fun HabitDto.toDomain(): Habit = Habit(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    name = name,
    scheduleType = HabitScheduleType.fromName(scheduleType),
    scheduleDays = parseScheduleDays(scheduleDays),
    sortOrder = sortOrder,
    deletedAt = deletedAt,
    syncedAt = updatedAt,
)

fun HabitCompletion.toDto(): HabitCompletionDto = HabitCompletionDto(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    habitId = habitId,
    completionDate = completionDate,
)

fun HabitCompletionDto.toDomain(): HabitCompletion = HabitCompletion(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    habitId = habitId,
    completionDate = completionDate,
    deletedAt = deletedAt,
    syncedAt = updatedAt,
)
