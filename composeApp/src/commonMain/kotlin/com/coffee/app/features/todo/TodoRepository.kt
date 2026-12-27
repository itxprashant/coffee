package com.coffee.app.features.todo

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.coffee.app.core.newId
import com.coffee.app.core.nowMillis
import com.coffee.app.db.CoffeeDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.coffee.app.db.Todo as DbTodo

class TodoRepository(
    private val db: CoffeeDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries get() = db.todoQueries

    fun observeAll(): Flow<List<TodoItem>> =
        queries.selectAll().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toDomain() } }

    fun observeActive(): Flow<List<TodoItem>> =
        queries.selectActiveOrderedByDue().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toDomain() } }

    fun countActive(): Flow<Long> =
        queries.countActive().asFlow().mapToList(dispatcher).map { it.firstOrNull() ?: 0L }

    fun add(title: String, notes: String = "", dueAt: Long? = null) {
        val now = nowMillis()
        queries.upsert(
            id = newId(),
            title = title,
            notes = notes,
            dueAt = dueAt,
            done = 0L,
            createdAt = now,
            completedAt = null,
        )
    }

    fun setDone(id: String, done: Boolean) {
        queries.setDone(
            done = if (done) 1L else 0L,
            completedAt = if (done) nowMillis() else null,
            id = id,
        )
    }

    fun delete(id: String) = queries.deleteById(id)
}

private fun DbTodo.toDomain(): TodoItem = TodoItem(
    id = id,
    title = title,
    notes = notes,
    dueAt = dueAt,
    done = done == 1L,
    createdAt = createdAt,
    completedAt = completedAt,
)
