package com.coffee.app.module

import kotlinx.serialization.Serializable

@Serializable
data class ModuleCatalogEntry(
    val id: String,
    val title: String,
    val tagline: String,
    val version: String,
    val apiVersion: Int,
    val accent: String,
    val dexSizeBytes: Long,
)

@Serializable
data class ModuleCatalog(
    val modules: List<ModuleCatalogEntry> = emptyList(),
    val updatedAt: Long = 0L,
)

data class ModuleStoreUiState(
    val baseUrl: String = "",
    val catalog: ModuleCatalog? = null,
    val loading: Boolean = false,
    val installingId: String? = null,
    val error: String? = null,
)
