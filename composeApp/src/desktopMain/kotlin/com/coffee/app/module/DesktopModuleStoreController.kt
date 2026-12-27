package com.coffee.app.module

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class DesktopModuleStoreController(
    private val onInstalled: () -> Unit,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) { json(json) }
    }

    private val _state = MutableStateFlow(
        ModuleStoreUiState(baseUrl = DEFAULT_BASE_URL),
    )

    val state: StateFlow<ModuleStoreUiState> = _state.asStateFlow()

    companion object {
        const val DEFAULT_BASE_URL = "https://4-246-65-142.sslip.io/coffee-marketplace"
    }

    private fun moduleDir(moduleId: String): File =
        File(System.getProperty("user.home"), ".coffee/coffee_modules/$moduleId")

    suspend fun refreshCatalog() {
        val baseUrl = _state.value.baseUrl.trimEnd('/')
        _state.update { it.copy(loading = true, error = null) }
        try {
            val catalog = client.get("$baseUrl/catalog.json").body<ModuleCatalog>()
            _state.update { it.copy(catalog = catalog, loading = false) }
        } catch (e: Exception) {
            _state.update {
                it.copy(loading = false, error = e.message ?: "Could not load store catalog")
            }
        }
    }

    suspend fun install(moduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = _state.value.baseUrl.trimEnd('/')
        _state.update { it.copy(installingId = moduleId, error = null) }
        try {
            val targetDir = moduleDir(moduleId)
            targetDir.mkdirs()

            val manifestBytes = client.get("$baseUrl/modules/$moduleId/manifest.json").readRawBytes()
            File(targetDir, "manifest.json").writeBytes(manifestBytes)

            // Store serves DEX for Android; desktop sideloads use module.jar placed manually.
            // Try jar first for desktop-native bundles, fall back to dex for catalog parity.
            val jarUrl = "$baseUrl/modules/$moduleId/module.jar"
            val jarResponse = runCatching { client.get(jarUrl).readRawBytes() }
            if (jarResponse.isSuccess) {
                File(targetDir, "module.jar").writeBytes(jarResponse.getOrThrow())
            } else {
                val dexBytes = client.get("$baseUrl/modules/$moduleId/module.dex").readRawBytes()
                File(targetDir, "module.dex").writeBytes(dexBytes)
                return@withContext Result.failure(
                    IllegalStateException("Store module is Android-only (module.dex). Import a desktop module.jar instead."),
                )
            }

            _state.update { it.copy(installingId = null) }
            onInstalled()
            Result.success(Unit)
        } catch (e: Exception) {
            _state.update { it.copy(installingId = null, error = e.message ?: "Install failed") }
            Result.failure(e)
        }
    }

    suspend fun uninstall(moduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            moduleDir(moduleId).deleteRecursively()
            onInstalled()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isInstalled(moduleId: String): Boolean =
        moduleDir(moduleId).let { it.isDirectory && File(it, "module.jar").exists() }

    fun close() {
        client.close()
    }
}

fun catalogAccentColor(accent: String): ModuleAccent =
    runCatching { ModuleAccent.valueOf(accent.uppercase()) }.getOrDefault(ModuleAccent.HONEY)
