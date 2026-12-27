package com.coffee.app.core

import app.cash.sqldelight.db.SqlDriver
import com.coffee.app.db.CoffeeDatabase

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(factory: DatabaseDriverFactory): CoffeeDatabase {
    return CoffeeDatabase(factory.createDriver())
}
