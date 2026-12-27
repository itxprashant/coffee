package com.coffee.app.module

import kotlinx.serialization.Serializable

/** Display payload for a module-owned home screen widget. */
@Serializable
data class ModuleWidgetSnapshot(
    val moduleId: String,
    val title: String,
    val headline: String,
    val subtitle: String = "",
    val detailLines: List<String> = emptyList(),
    val updatedAt: Long = 0L,
    val error: String? = null,
)
