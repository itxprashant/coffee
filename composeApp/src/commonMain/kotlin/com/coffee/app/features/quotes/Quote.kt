package com.coffee.app.features.quotes

import kotlinx.serialization.Serializable

@Serializable
data class Quote(
    val text: String,
    val author: String,
) {
    // Stable id derived from content, so favorites survive list reordering.
    val id: String get() = "${author}:${text.take(24)}"
}
