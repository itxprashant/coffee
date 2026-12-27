package com.coffee.sync

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import java.sql.ResultSet

class Database(jdbcUrl: String, username: String, password: String) {
    private val dataSource = HikariDataSource(
        HikariConfig().apply {
            this.jdbcUrl = jdbcUrl
            this.username = username
            this.password = password
            maximumPoolSize = 5
        },
    )

    init {
        Flyway.configure()
            .dataSource(dataSource)
            .load()
            .migrate()
    }

    fun pullSince(since: Long): List<LifeLogEntryDto> =
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                """
                SELECT id, created_at, updated_at, deleted_at, entry_date, title, body, mood, tags, entry_type
                FROM life_log_entries
                WHERE updated_at > ?
                ORDER BY updated_at ASC
                """.trimIndent(),
            ).use { stmt ->
                stmt.setLong(1, since)
                stmt.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            add(rs.toDto())
                        }
                    }
                }
            }
        }

    fun push(entries: List<LifeLogEntryDto>): PushResponse {
        var accepted = 0
        var skipped = 0
        dataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(
                """
                INSERT INTO life_log_entries (
                    id, created_at, updated_at, deleted_at, entry_date, title, body, mood, tags, entry_type
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    created_at = EXCLUDED.created_at,
                    updated_at = EXCLUDED.updated_at,
                    deleted_at = EXCLUDED.deleted_at,
                    entry_date = EXCLUDED.entry_date,
                    title = EXCLUDED.title,
                    body = EXCLUDED.body,
                    mood = EXCLUDED.mood,
                    tags = EXCLUDED.tags,
                    entry_type = EXCLUDED.entry_type
                WHERE life_log_entries.updated_at < EXCLUDED.updated_at
                """.trimIndent(),
            ).use { stmt ->
                for (entry in entries) {
                    stmt.setString(1, entry.id)
                    stmt.setLong(2, entry.createdAt)
                    stmt.setLong(3, entry.updatedAt)
                    if (entry.deletedAt != null) stmt.setLong(4, entry.deletedAt) else stmt.setNull(4, java.sql.Types.BIGINT)
                    stmt.setString(5, entry.entryDate)
                    stmt.setString(6, entry.title)
                    stmt.setString(7, entry.body)
                    if (entry.mood != null) stmt.setString(8, entry.mood) else stmt.setNull(8, java.sql.Types.VARCHAR)
                    stmt.setString(9, entry.tags)
                    stmt.setString(10, entry.entryType)
                    val updated = stmt.executeUpdate()
                    if (updated > 0) accepted++ else skipped++
                }
            }
            conn.commit()
        }
        return PushResponse(accepted = accepted, skipped = skipped)
    }

    fun pullHabitsSince(since: Long): List<HabitDto> =
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                """
                SELECT id, created_at, updated_at, deleted_at, name, schedule_type, schedule_days, sort_order
                FROM habits
                WHERE updated_at > ?
                ORDER BY updated_at ASC
                """.trimIndent(),
            ).use { stmt ->
                stmt.setLong(1, since)
                stmt.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            add(rs.toHabitDto())
                        }
                    }
                }
            }
        }

    fun pushHabits(habits: List<HabitDto>): PushResponse {
        var accepted = 0
        var skipped = 0
        dataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(
                """
                INSERT INTO habits (
                    id, created_at, updated_at, deleted_at, name, schedule_type, schedule_days, sort_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    created_at = EXCLUDED.created_at,
                    updated_at = EXCLUDED.updated_at,
                    deleted_at = EXCLUDED.deleted_at,
                    name = EXCLUDED.name,
                    schedule_type = EXCLUDED.schedule_type,
                    schedule_days = EXCLUDED.schedule_days,
                    sort_order = EXCLUDED.sort_order
                WHERE habits.updated_at < EXCLUDED.updated_at
                """.trimIndent(),
            ).use { stmt ->
                for (habit in habits) {
                    stmt.setString(1, habit.id)
                    stmt.setLong(2, habit.createdAt)
                    stmt.setLong(3, habit.updatedAt)
                    if (habit.deletedAt != null) stmt.setLong(4, habit.deletedAt) else stmt.setNull(4, java.sql.Types.BIGINT)
                    stmt.setString(5, habit.name)
                    stmt.setString(6, habit.scheduleType)
                    stmt.setString(7, habit.scheduleDays)
                    stmt.setInt(8, habit.sortOrder)
                    val updated = stmt.executeUpdate()
                    if (updated > 0) accepted++ else skipped++
                }
            }
            conn.commit()
        }
        return PushResponse(accepted = accepted, skipped = skipped)
    }

    fun pullCompletionsSince(since: Long): List<HabitCompletionDto> =
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                """
                SELECT id, created_at, updated_at, deleted_at, habit_id, completion_date
                FROM habit_completions
                WHERE updated_at > ?
                ORDER BY updated_at ASC
                """.trimIndent(),
            ).use { stmt ->
                stmt.setLong(1, since)
                stmt.executeQuery().use { rs ->
                    buildList {
                        while (rs.next()) {
                            add(rs.toCompletionDto())
                        }
                    }
                }
            }
        }

    fun pushCompletions(completions: List<HabitCompletionDto>): PushResponse {
        var accepted = 0
        var skipped = 0
        dataSource.connection.use { conn ->
            conn.autoCommit = false
            conn.prepareStatement(
                """
                INSERT INTO habit_completions (
                    id, created_at, updated_at, deleted_at, habit_id, completion_date
                ) VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    created_at = EXCLUDED.created_at,
                    updated_at = EXCLUDED.updated_at,
                    deleted_at = EXCLUDED.deleted_at,
                    habit_id = EXCLUDED.habit_id,
                    completion_date = EXCLUDED.completion_date
                WHERE habit_completions.updated_at < EXCLUDED.updated_at
                """.trimIndent(),
            ).use { stmt ->
                for (completion in completions) {
                    stmt.setString(1, completion.id)
                    stmt.setLong(2, completion.createdAt)
                    stmt.setLong(3, completion.updatedAt)
                    if (completion.deletedAt != null) stmt.setLong(4, completion.deletedAt) else stmt.setNull(4, java.sql.Types.BIGINT)
                    stmt.setString(5, completion.habitId)
                    stmt.setString(6, completion.completionDate)
                    val updated = stmt.executeUpdate()
                    if (updated > 0) accepted++ else skipped++
                }
            }
            conn.commit()
        }
        return PushResponse(accepted = accepted, skipped = skipped)
    }

    private fun ResultSet.toHabitDto(): HabitDto {
        val deletedAt = getObject("deleted_at") as Long?
        return HabitDto(
            id = getString("id"),
            createdAt = getLong("created_at"),
            updatedAt = getLong("updated_at"),
            deletedAt = deletedAt,
            name = getString("name"),
            scheduleType = getString("schedule_type"),
            scheduleDays = getString("schedule_days"),
            sortOrder = getInt("sort_order"),
        )
    }

    private fun ResultSet.toCompletionDto(): HabitCompletionDto {
        val deletedAt = getObject("deleted_at") as Long?
        return HabitCompletionDto(
            id = getString("id"),
            createdAt = getLong("created_at"),
            updatedAt = getLong("updated_at"),
            deletedAt = deletedAt,
            habitId = getString("habit_id"),
            completionDate = getString("completion_date"),
        )
    }

    private fun ResultSet.toDto(): LifeLogEntryDto {
        val deletedAt = getObject("deleted_at") as Long?
        val mood = getString("mood")
        return LifeLogEntryDto(
            id = getString("id"),
            createdAt = getLong("created_at"),
            updatedAt = getLong("updated_at"),
            deletedAt = deletedAt,
            entryDate = getString("entry_date"),
            title = getString("title"),
            body = getString("body"),
            mood = mood,
            tags = getString("tags"),
            entryType = getString("entry_type"),
        )
    }

    fun close() {
        dataSource.close()
    }
}
