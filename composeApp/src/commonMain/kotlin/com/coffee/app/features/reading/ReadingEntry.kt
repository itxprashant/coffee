package com.coffee.app.features.reading

enum class ReadingType(val label: String) {
    BOOK("Book"),
    LINK("Link"),
    ARTICLE("Article"),
}

enum class ReadingStatus(val label: String) {
    TO_READ("To read"),
    READING("Reading"),
    DONE("Finished"),
}

data class ReadingEntry(
    val id: String,
    val type: ReadingType,
    val title: String,
    val authorOrUrl: String,
    val status: ReadingStatus,
    val notes: String,
    val addedAt: Long,
    val updatedAt: Long,
)
