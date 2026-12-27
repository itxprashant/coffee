package com.coffee.app.features.diary

import com.coffee.app.core.todayDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

sealed interface DateRange {
    data object All : DateRange
    data object Today : DateRange
    data object ThisWeek : DateRange
    data class OnDate(val iso: String) : DateRange
}

data class LifeLogFilter(
    val dateRange: DateRange = DateRange.All,
    val entryType: LogEntryType? = null,
    val tag: String? = null,
)

fun DateRange.startDate(): LocalDate? = when (this) {
    DateRange.All -> null
    DateRange.Today -> todayDate()
    DateRange.ThisWeek -> weekStart(todayDate())
    is DateRange.OnDate -> LocalDate.parse(iso)
}

fun DateRange.endDate(): LocalDate? = when (this) {
    DateRange.All -> null
    DateRange.Today -> todayDate()
    DateRange.ThisWeek -> todayDate()
    is DateRange.OnDate -> LocalDate.parse(iso)
}

private fun weekStart(today: LocalDate): LocalDate {
    val daysFromMonday = (today.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal + 7) % 7
    return today.minus(daysFromMonday, DateTimeUnit.DAY)
}

fun normalizeTags(input: String): List<String> =
    input.split(",")
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()

fun normalizeTags(tags: List<String>): List<String> =
    tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
