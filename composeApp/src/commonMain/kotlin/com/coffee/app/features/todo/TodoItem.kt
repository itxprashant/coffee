package com.coffee.app.features.todo

data class TodoItem(
    val id: String,
    val title: String,
    val notes: String,
    val dueAt: Long?,
    val done: Boolean,
    val createdAt: Long,
    val completedAt: Long?,
)
