package com.coffee.app.features.habits

import com.coffee.app.core.todayDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class HabitRhythmDay(
    val date: LocalDate,
    val due: Boolean,
    val completed: Boolean,
)

data class HabitRhythmStats(
    val days: List<HabitRhythmDay>,
    val currentRhythm: Int,
    val bestRhythm: Int,
)

object HabitRhythm {
    fun compute(
        habit: Habit,
        completedDates: Set<LocalDate>,
        today: LocalDate = todayDate(),
        windowDays: Int = 28,
    ): HabitRhythmStats {
        val start = today.minus(windowDays - 1, DateTimeUnit.DAY)
        val days = buildDayList(habit, completedDates, start, today)
        return HabitRhythmStats(
            days = days,
            currentRhythm = currentRhythm(habit, completedDates, today),
            bestRhythm = bestRhythmInWindow(days),
        )
    }

    private fun buildDayList(
        habit: Habit,
        completedDates: Set<LocalDate>,
        start: LocalDate,
        end: LocalDate,
    ): List<HabitRhythmDay> {
        val result = mutableListOf<HabitRhythmDay>()
        var date = start
        while (date <= end) {
            val due = habit.isDueOn(date)
            result += HabitRhythmDay(
                date = date,
                due = due,
                completed = due && date in completedDates,
            )
            date = date.plus(1, DateTimeUnit.DAY)
        }
        return result
    }

    /**
     * Consecutive completed scheduled days ending at the most recent completed due day
     * on or before [today]. If today is due but not yet completed, count through yesterday.
     */
    fun currentRhythm(
        habit: Habit,
        completedDates: Set<LocalDate>,
        today: LocalDate = todayDate(),
    ): Int {
        var rhythm = 0
        var date = today
        if (habit.isDueOn(today) && today !in completedDates) {
            date = today.minus(1, DateTimeUnit.DAY)
        }
        val earliest = today.minus(365, DateTimeUnit.DAY)
        while (date >= earliest) {
            when {
                !habit.isDueOn(date) -> date = date.minus(1, DateTimeUnit.DAY)
                date in completedDates -> {
                    rhythm++
                    date = date.minus(1, DateTimeUnit.DAY)
                }
                else -> return rhythm
            }
        }
        return rhythm
    }

    private fun bestRhythmInWindow(days: List<HabitRhythmDay>): Int {
        var best = 0
        var run = 0
        for (day in days) {
            when {
                !day.due -> Unit
                day.completed -> {
                    run++
                    if (run > best) best = run
                }
                else -> run = 0
            }
        }
        return best
    }
}

fun completionDatesFrom(completions: List<HabitCompletion>): Set<LocalDate> =
    completions
        .filter { it.deletedAt == null }
        .mapNotNull { runCatching { LocalDate.parse(it.completionDate) }.getOrNull() }
        .toSet()
