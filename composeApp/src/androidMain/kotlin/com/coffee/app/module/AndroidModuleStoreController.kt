package com.coffee.app.module

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.call.body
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

class AndroidModuleStoreController(
    private val appContext: Context,
    private val onInstalled: () -> Unit,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = HttpClient(io.ktor.client.engine.okhttp.OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
    }

    private val _state = MutableStateFlow(
        ModuleStoreUiState(baseUrl = DEFAULT_BASE_URL),
    )

    val state: StateFlow<ModuleStoreUiState> = _state.asStateFlow()

    companion object {
        const val DEFAULT_BASE_URL = "https://4-246-65-142.sslip.io/coffee-marketplace"
    }

    suspend fun refreshCatalog() {
        val baseUrl = _state.value.baseUrl.trimEnd('/')
        _state.update { it.copy(loading = true, error = null) }
        try {
            val catalog = client.get("$baseUrl/catalog.json").body<ModuleCatalog>()
            _state.update { it.copy(catalog = catalog, loading = false) }
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    loading = false,
                    error = e.message ?: "Could not load store catalog",
                )
            }
        }
    }

    suspend fun install(moduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = _state.value.baseUrl.trimEnd('/')
        _state.update { it.copy(installingId = moduleId, error = null) }
        try {
            val targetDir = appModuleDir(moduleId)
            targetDir.mkdirs()

            val manifestBytes = client.get("$baseUrl/modules/$moduleId/manifest.json").readRawBytes()
            File(targetDir, "manifest.json").writeBytes(manifestBytes)

            val dexBytes = client.get("$baseUrl/modules/$moduleId/module.dex").readRawBytes()
            File(targetDir, "module.dex").writeBytes(dexBytes)

            _state.update { it.copy(installingId = null) }
            onInstalled()
            Result.success(Unit)
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    installingId = null,
                    error = e.message ?: "Install failed",
                )
            }
            Result.failure(e)
        }
    }

    suspend fun uninstall(moduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            appModuleDir(moduleId).deleteRecursively()
            onInstalled()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isInstalled(moduleId: String): Boolean =
        appModuleDir(moduleId).let { it.isDirectory && File(it, "module.dex").exists() }

    fun close() {
        client.close()
    }

    private fun appModuleDir(moduleId: String): File =
        File(appContext.filesDir, "coffee_modules/$moduleId")
}

fun catalogAccentColor(accent: String): ModuleAccent =
    runCatching { ModuleAccent.valueOf(accent.uppercase()) }.getOrDefault(ModuleAccent.HONEY)
