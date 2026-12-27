package com.coffee.app.features.habits

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

enum class HabitScheduleType {
    DAILY,
    WEEKDAYS,
    ;

    companion object {
        fun fromName(name: String): HabitScheduleType =
            entries.firstOrNull { it.name == name } ?: DAILY
    }
}

data class Habit(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val name: String,
    val scheduleType: HabitScheduleType = HabitScheduleType.DAILY,
    val scheduleDays: Set<Int> = emptySet(),
    val sortOrder: Int = 0,
    val deletedAt: Long? = null,
    val syncedAt: Long? = null,
) {
    fun isDueOn(date: LocalDate): Boolean = when (scheduleType) {
        HabitScheduleType.DAILY -> true
        HabitScheduleType.WEEKDAYS -> date.dayOfWeek.isoDayNumber() in scheduleDays
    }
}

data class HabitCompletion(
    val id: String,
    val createdAt: Long,
    val updatedAt: Long,
    val habitId: String,
    val completionDate: String,
    val deletedAt: Long? = null,
    val syncedAt: Long? = null,
)

fun DayOfWeek.isoDayNumber(): Int = when (this) {
    DayOfWeek.MONDAY -> 1
    DayOfWeek.TUESDAY -> 2
    DayOfWeek.WEDNESDAY -> 3
    DayOfWeek.THURSDAY -> 4
    DayOfWeek.FRIDAY -> 5
    DayOfWeek.SATURDAY -> 6
    DayOfWeek.SUNDAY -> 7
    else -> 1
}

fun parseScheduleDays(raw: String): Set<Int> =
    if (raw.isBlank()) {
        emptySet()
    } else {
        raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }

fun formatScheduleDays(days: Set<Int>): String =
    days.sorted().joinToString(",")

fun scheduleLabel(habit: Habit): String = when (habit.scheduleType) {
    HabitScheduleType.DAILY -> "Every day"
    HabitScheduleType.WEEKDAYS -> {
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        habit.scheduleDays.sorted().joinToString(", ") { day ->
            labels.getOrElse(day - 1) { "?" }
        }.ifBlank { "Pick days" }
    }
}
