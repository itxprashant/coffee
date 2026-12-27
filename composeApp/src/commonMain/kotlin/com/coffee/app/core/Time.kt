package com.coffee.app.core

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

fun todayDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

fun epochDay(): Long = todayDate().toEpochDays().toLong()

private fun LocalDate.endOfDayMillis(): Long {
    val tz = TimeZone.currentSystemDefault()
    return atTime(LocalTime(23, 59, 59)).toInstant(tz).toEpochMilliseconds()
}

fun endOfTodayMillis(): Long = todayDate().endOfDayMillis()

fun dueLabel(dueAt: Long): String {
    val tz = TimeZone.currentSystemDefault()
    val due = kotlinx.datetime.Instant.fromEpochMilliseconds(dueAt).toLocalDateTime(tz).date
    val today = todayDate()
    val days = due.toEpochDays() - today.toEpochDays()
    return when {
        days < 0 -> "Overdue"
        days == 0 -> "Today"
        days == 1 -> "Tomorrow"
        days in 2..6 -> due.pretty()
        else -> due.pretty()
    }
}

private val monthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

fun LocalDate.pretty(): String = "${dayOfMonth} ${monthNames[monthNumber - 1]} $year"

fun formatTime(millis: Long): String {
    val time = kotlinx.datetime.Instant.fromEpochMilliseconds(millis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .time
    val hour = time.hour
    val minute = time.minute
    val amPm = if (hour < 12) "am" else "pm"
    val h12 = when (val h = hour % 12) {
        0 -> 12
        else -> h
    }
    return if (minute == 0) "$h12$amPm" else "$h12:${minute.toString().padStart(2, '0')}$amPm"
}

fun formatTime24(millis: Long): String {
    val time = kotlinx.datetime.Instant.fromEpochMilliseconds(millis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .time
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

fun formatDateTime(millis: Long): String {
    val dateTime = kotlinx.datetime.Instant.fromEpochMilliseconds(millis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    return "${dateTime.date.pretty()} · ${formatTime(millis)}"
}

fun millisToLocalDate(millis: Long): LocalDate =
    kotlinx.datetime.Instant.fromEpochMilliseconds(millis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date

fun combineDateAndTime(date: LocalDate, timeText: String): Long? {
    val parts = timeText.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return date.atTime(LocalTime(hour, minute))
        .toInstant(TimeZone.currentSystemDefault())
        .toEpochMilliseconds()
}

fun sectionDateLabel(iso: String): String {
    val date = try {
        LocalDate.parse(iso)
    } catch (_: Exception) {
        return iso
    }
    val today = todayDate()
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    return when (date) {
        today -> "Today"
        yesterday -> "Yesterday"
        else -> date.pretty()
    }
}

fun newId(): String =
    "${nowMillis().toString(36)}-${(0..Int.MAX_VALUE).random().toString(36)}"

private fun currentHour(): Int =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour

fun greeting(): String = when (currentHour()) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Resting hours"
}

fun greetingSubtitle(): String = when (currentHour()) {
    in 5..11 -> "A fresh cup, a fresh start."
    in 12..16 -> "Take a breath. You're doing fine."
    in 17..21 -> "Wind down, gently."
    else -> "Be kind to yourself tonight."
}
