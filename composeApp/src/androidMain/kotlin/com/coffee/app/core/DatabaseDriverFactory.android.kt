package com.coffee.app.core

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.coffee.app.db.CoffeeDatabase

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = CoffeeDatabase.Schema,
            context = context,
            name = "coffee.db",
            callback = object : AndroidSqliteDriver.Callback(CoffeeDatabase.Schema) {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    migrateDiaryEntryType(db)
                    migrateHabitTables(db)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    if (oldVersion >= newVersion) return
                    migrateDiaryEntryType(db)
                    migrateHabitTables(db)
                }
            },
        )
    }
}

private fun migrateDiaryEntryType(db: SupportSQLiteDatabase) {
    try {
        db.execSQL("ALTER TABLE diaryEntry ADD COLUMN entryType TEXT NOT NULL DEFAULT 'NOTE'")
    } catch (_: Exception) {
        // Column already present on fresh installs with the updated schema.
    }
    db.execSQL("CREATE INDEX IF NOT EXISTS diaryEntry_entryType ON diaryEntry(entryType)")
    try {
        db.execSQL("ALTER TABLE diaryEntry ADD COLUMN deletedAt INTEGER")
    } catch (_: Exception) {
        // Column already present.
    }
    try {
        db.execSQL("ALTER TABLE diaryEntry ADD COLUMN syncedAt INTEGER")
    } catch (_: Exception) {
        // Column already present.
    }
}

private fun migrateHabitTables(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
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
    )
    db.execSQL("CREATE INDEX IF NOT EXISTS habit_sortOrder ON habit(sortOrder)")
    db.execSQL(
        """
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
    )
    db.execSQL(
        "CREATE INDEX IF NOT EXISTS habitCompletion_habitId_date ON habitCompletion(habitId, completionDate)",
    )
}
