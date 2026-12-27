package com.coffee.app.core

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.coffee.app.db.CoffeeDatabase
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val dir = File(System.getProperty("user.home"), ".coffee").apply { mkdirs() }
        val dbFile = File(dir, "coffee.db")
        val freshInstall = !dbFile.exists()

        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (freshInstall) {
            CoffeeDatabase.Schema.create(driver)
        } else {
            migrateHabitTables(driver)
        }
        return driver
    }
}

private fun migrateHabitTables(driver: SqlDriver) {
    driver.execute(
        identifier = null,
        sql = """
            CREATE TABLE IF NOT EXISTS habit (
                id TEXT NOT NULL PRIMARY KEY,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                deletedAt INTEGER,
                syncedAt INTEGER,
                name TEXT NOT NULL,
                scheduleType TEXT NOT NULL DEFAULT 'DAILY',
                scheduleDays TEXT NOT NULL DEFAULT '',
                sortOrder INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent(),
        parameters = 0,
    )
    driver.execute(
        identifier = null,
        sql = "CREATE INDEX IF NOT EXISTS habit_sortOrder ON habit(sortOrder)",
        parameters = 0,
    )
    driver.execute(
        identifier = null,
        sql = """
            CREATE TABLE IF NOT EXISTS habitCompletion (
                id TEXT NOT NULL PRIMARY KEY,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                deletedAt INTEGER,
                syncedAt INTEGER,
                habitId TEXT NOT NULL,
                completionDate TEXT NOT NULL
            )
        """.trimIndent(),
        parameters = 0,
    )
    driver.execute(
        identifier = null,
        sql = "CREATE INDEX IF NOT EXISTS habitCompletion_habitId_date ON habitCompletion(habitId, completionDate)",
        parameters = 0,
    )
}
