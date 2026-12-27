package com.coffee.app.features.habits

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.coffee.app.core.newId
import com.coffee.app.core.nowMillis
import com.coffee.app.core.todayDate
import com.coffee.app.db.CoffeeDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import com.coffee.app.db.Habit as DbHabit
import com.coffee.app.db.HabitCompletion as DbHabitCompletion

data class HabitTodayItem(
    val habit: Habit,
    val completed: Boolean,
)

class HabitRepository(
    private val db: CoffeeDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val habitQueries get() = db.habitQueries
    private val completionQueries get() = db.habitCompletionQueries

    fun observeActiveHabits(): Flow<List<Habit>> =
        habitQueries.selectAllActive()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeDueToday(date: String = todayDate().toString()): Flow<List<HabitTodayItem>> {
        val localDate = kotlinx.datetime.LocalDate.parse(date)
        return combine(
            observeActiveHabits(),
            completionQueries.selectActiveByDate(date)
                .asFlow()
                .mapToList(dispatcher)
                .map { rows -> rows.map { it.toDomain() } },
        ) { habits, completions ->
            val completedIds = completions.map { it.habitId }.toSet()
            habits
                .filter { it.isDueOn(localDate) }
                .map { habit ->
                    HabitTodayItem(
                        habit = habit,
                        completed = habit.id in completedIds,
                    )
                }
        }.distinctUntilChanged()
    }

    fun observeTodayProgress(): Flow<Pair<Int, Int>> =
        observeDueToday().map { items ->
            val total = items.size
            val done = items.count { it.completed }
            done to total
        }.distinctUntilChanged()

    fun observeHabitRhythm(habitId: String, windowDays: Int = 28): Flow<HabitRhythmStats> {
        val today = todayDate()
        val sinceRhythm = today.minus(364, DateTimeUnit.DAY).toString()
        return combine(
            observeActiveHabits().map { habits -> habits.firstOrNull { it.id == habitId } },
            completionQueries.selectActiveByHabitSince(habitId, sinceRhythm)
                .asFlow()
                .mapToList(dispatcher)
                .map { rows -> rows.map { it.toDomain() } },
        ) { habit, completions ->
            if (habit == null) {
                HabitRhythmStats(emptyList(), 0, 0)
            } else {
                HabitRhythm.compute(
                    habit = habit,
                    completedDates = completionDatesFrom(completions),
                    today = today,
                    windowDays = windowDays,
                )
            }
        }.distinctUntilChanged()
    }

    fun observeAllRhythms(windowDays: Int = 7): Flow<Map<String, HabitRhythmStats>> {
        val today = todayDate()
        val sinceRhythm = today.minus(364, DateTimeUnit.DAY).toString()
        return combine(
            observeActiveHabits(),
            completionQueries.selectActiveSince(sinceRhythm)
                .asFlow()
                .mapToList(dispatcher)
                .map { rows -> rows.map { it.toDomain() } },
        ) { habits, completions ->
            val byHabit = completions.groupBy { it.habitId }
            habits.associate { habit ->
                habit.id to HabitRhythm.compute(
                    habit = habit,
                    completedDates = completionDatesFrom(byHabit[habit.id].orEmpty()),
                    today = today,
                    windowDays = windowDays,
                )
            }
        }.distinctUntilChanged()
    }

    suspend fun get(id: String): Habit? = withContext(dispatcher) {
        habitQueries.selectById(id).executeAsOneOrNull()?.toDomain()?.takeIf { it.deletedAt == null }
    }

    suspend fun save(
        name: String,
        scheduleType: HabitScheduleType,
        scheduleDays: Set<Int>,
        existingId: String? = null,
    ) = withContext(dispatcher) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withContext

        val now = nowMillis()
        val existing = existingId?.let { habitQueries.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: newId()
        val sortOrder = existing?.sortOrder?.toInt() ?: nextSortOrder()

        habitQueries.upsert(
            id = id,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null,
            syncedAt = existing?.syncedAt,
            name = trimmed,
            scheduleType = scheduleType.name,
            scheduleDays = formatScheduleDays(scheduleDays),
            sortOrder = sortOrder.toLong(),
        )
    }

    suspend fun delete(id: String) = withContext(dispatcher) {
        val existing = habitQueries.selectById(id).executeAsOneOrNull() ?: return@withContext
        val now = nowMillis()
        habitQueries.upsert(
            id = existing.id,
            createdAt = existing.createdAt,
            updatedAt = now,
            deletedAt = now,
            syncedAt = existing.syncedAt,
            name = existing.name,
            scheduleType = existing.scheduleType,
            scheduleDays = existing.scheduleDays,
            sortOrder = existing.sortOrder,
        )
    }

    suspend fun toggleCompletion(habitId: String, date: String = todayDate().toString()) =
        withContext(dispatcher) {
            val existing = completionQueries.selectByHabitAndDate(habitId, date).executeAsOneOrNull()
            val now = nowMillis()
            if (existing == null || existing.deletedAt != null) {
                completionQueries.upsert(
                    id = existing?.id ?: newId(),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    deletedAt = null,
                    syncedAt = existing?.syncedAt,
                    habitId = habitId,
                    completionDate = date,
                )
            } else {
                completionQueries.upsert(
                    id = existing.id,
                    createdAt = existing.createdAt,
                    updatedAt = now,
                    deletedAt = now,
                    syncedAt = existing.syncedAt,
                    habitId = habitId,
                    completionDate = date,
                )
            }
        }

    suspend fun activeHabitCount(): Long = withContext(dispatcher) {
        habitQueries.countActive().executeAsOne()
    }

    suspend fun pendingHabitsForSync(): List<Habit> = withContext(dispatcher) {
        habitQueries.selectPendingSync().executeAsList().map { it.toDomain() }
    }

    suspend fun pendingCompletionsForSync(): List<HabitCompletion> = withContext(dispatcher) {
        completionQueries.selectPendingSync().executeAsList().map { it.toDomain() }
    }

    suspend fun applyRemoteHabit(habit: Habit) = withContext(dispatcher) {
        val local = habitQueries.selectById(habit.id).executeAsOneOrNull()
        if (local != null && local.updatedAt > habit.updatedAt) return@withContext
        habitQueries.upsert(
            id = habit.id,
            createdAt = habit.createdAt,
            updatedAt = habit.updatedAt,
            deletedAt = habit.deletedAt,
            syncedAt = habit.updatedAt,
            name = habit.name,
            scheduleType = habit.scheduleType.name,
            scheduleDays = formatScheduleDays(habit.scheduleDays),
            sortOrder = habit.sortOrder.toLong(),
        )
    }

    suspend fun applyRemoteCompletion(completion: HabitCompletion) = withContext(dispatcher) {
        val local = completionQueries.selectById(completion.id).executeAsOneOrNull()
        if (local != null && local.updatedAt > completion.updatedAt) return@withContext
        completionQueries.upsert(
            id = completion.id,
            createdAt = completion.createdAt,
            updatedAt = completion.updatedAt,
            deletedAt = completion.deletedAt,
            syncedAt = completion.updatedAt,
            habitId = completion.habitId,
            completionDate = completion.completionDate,
        )
    }

    suspend fun markHabitsSynced(ids: Collection<String>) = withContext(dispatcher) {
        ids.forEach { habitQueries.markSynced(it) }
    }

    suspend fun markCompletionsSynced(ids: Collection<String>) = withContext(dispatcher) {
        ids.forEach { completionQueries.markSynced(it) }
    }

    private fun nextSortOrder(): Int {
        val max = habitQueries.selectAllActive().executeAsList().maxOfOrNull { it.sortOrder.toInt() }
        return (max ?: -1) + 1
    }
}

private fun DbHabit.toDomain(): Habit = Habit(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    name = name,
    scheduleType = HabitScheduleType.fromName(scheduleType),
    scheduleDays = parseScheduleDays(scheduleDays),
    sortOrder = sortOrder.toInt(),
    deletedAt = deletedAt,
    syncedAt = syncedAt,
)

private fun DbHabitCompletion.toDomain(): HabitCompletion = HabitCompletion(
    id = id,
    createdAt = createdAt,
    updatedAt = updatedAt,
    habitId = habitId,
    completionDate = completionDate,
    deletedAt = deletedAt,
    syncedAt = syncedAt,
)
