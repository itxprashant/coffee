package com.coffee.app.features.diary

import kotlinx.coroutines.flow.StateFlow

data class LifeLogSyncConfig(
    val baseUrl: String,
    val username: String,
    val password: String,
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://4-246-65-142.sslip.io/coffee-sync"

        fun default(): LifeLogSyncConfig = LifeLogSyncConfig(
            baseUrl = DEFAULT_BASE_URL,
            username = "prashant",
            password = "skywalker",
        )
    }
}

data class LifeLogSyncUiState(
    val configured: Boolean = false,
    val syncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val lastPulledCount: Int = 0,
    val error: String? = null,
)

interface LifeLogSyncController {
    val state: StateFlow<LifeLogSyncUiState>
    fun readConfig(): LifeLogSyncConfig?
    fun saveConfig(config: LifeLogSyncConfig)
    fun clearConfig()
    suspend fun syncNow(fullPull: Boolean = false): Result<Unit>
    fun scheduleBackgroundSync()
}
