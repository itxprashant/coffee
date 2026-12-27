package com.coffee.app.features.diary

import android.content.Context
import com.coffee.app.features.habits.HabitRepository
import com.coffee.app.sync.LifeLogSyncApi
import com.coffee.app.sync.LifeLogSyncWorker
import com.coffee.app.sync.SyncPreferences
import com.coffee.app.sync.toDomain
import com.coffee.app.sync.toDto
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.ConnectException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class AndroidLifeLogSyncController(
    context: Context,
    private val repository: DiaryRepository,
    private val habitRepository: HabitRepository,
) : LifeLogSyncController {
    private val appContext = context.applicationContext
    private val preferences = SyncPreferences(appContext)
    private val _state = MutableStateFlow(initialState())
    override val state: StateFlow<LifeLogSyncUiState> = _state.asStateFlow()

    init {
        ensureConfigured()
    }

    override fun readConfig(): LifeLogSyncConfig? = preferences.readConfig()

    override fun saveConfig(config: LifeLogSyncConfig) {
        preferences.saveConfig(config)
        _state.update { it.copy(configured = true, error = null) }
    }

    override fun clearConfig() {
        preferences.clearConfig()
        _state.value = LifeLogSyncUiState()
    }

    override suspend fun syncNow(fullPull: Boolean): Result<Unit> {
        val config = ensureConfigured()

        _state.update { it.copy(syncing = true, error = null) }

        return runCatching {
            val api = LifeLogSyncApi(config)
            try {
                var totalPulled = 0

                val lifeLogSince = when {
                    fullPull -> 0L
                    repository.activeCount() == 0L -> 0L
                    else -> preferences.lastPullSince
                }
                val pulledLifeLog = api.pull(lifeLogSince)
                var maxLifeLogUpdated = lifeLogSince
                for (dto in pulledLifeLog.entries) {
                    repository.applyRemote(dto.toDomain())
                    if (dto.updatedAt > maxLifeLogUpdated) maxLifeLogUpdated = dto.updatedAt
                }
                if (pulledLifeLog.entries.isNotEmpty()) {
                    preferences.lastPullSince = maxLifeLogUpdated
                }
                totalPulled += pulledLifeLog.entries.size

                val pendingLifeLog = repository.pendingForSync()
                if (pendingLifeLog.isNotEmpty()) {
                    api.push(pendingLifeLog.map { it.toDto() })
                    repository.markSynced(pendingLifeLog.map { it.id })
                }

                val habitsSince = when {
                    fullPull -> 0L
                    habitRepository.activeHabitCount() == 0L -> 0L
                    else -> preferences.lastPullSinceHabits
                }
                val pulledHabits = api.pullHabits(habitsSince)
                var maxHabitUpdated = habitsSince
                for (dto in pulledHabits.habits) {
                    habitRepository.applyRemoteHabit(dto.toDomain())
                    if (dto.updatedAt > maxHabitUpdated) maxHabitUpdated = dto.updatedAt
                }
                if (pulledHabits.habits.isNotEmpty()) {
                    preferences.lastPullSinceHabits = maxHabitUpdated
                }
                totalPulled += pulledHabits.habits.size

                val pendingHabits = habitRepository.pendingHabitsForSync()
                if (pendingHabits.isNotEmpty()) {
                    api.pushHabits(pendingHabits.map { it.toDto() })
                    habitRepository.markHabitsSynced(pendingHabits.map { it.id })
                }

                val completionsSince = if (fullPull) 0L else preferences.lastPullSinceHabitCompletions
                val pulledCompletions = api.pullCompletions(completionsSince)
                var maxCompletionUpdated = completionsSince
                for (dto in pulledCompletions.completions) {
                    habitRepository.applyRemoteCompletion(dto.toDomain())
                    if (dto.updatedAt > maxCompletionUpdated) maxCompletionUpdated = dto.updatedAt
                }
                if (pulledCompletions.completions.isNotEmpty()) {
                    preferences.lastPullSinceHabitCompletions = maxCompletionUpdated
                }
                totalPulled += pulledCompletions.completions.size

                val pendingCompletions = habitRepository.pendingCompletionsForSync()
                if (pendingCompletions.isNotEmpty()) {
                    api.pushCompletions(pendingCompletions.map { it.toDto() })
                    habitRepository.markCompletionsSynced(pendingCompletions.map { it.id })
                }

                val now = System.currentTimeMillis()
                preferences.lastSyncedAt = now
                _state.update {
                    it.copy(
                        configured = true,
                        syncing = false,
                        lastSyncedAt = now,
                        lastPulledCount = totalPulled,
                        error = null,
                    )
                }
            } finally {
                api.close()
            }
        }.onFailure { error ->
            _state.update {
                it.copy(
                    syncing = false,
                    error = syncErrorMessage(error),
                )
            }
        }
    }

    override fun scheduleBackgroundSync() {
        LifeLogSyncWorker.schedulePeriodic(appContext)
    }

    private fun ensureConfigured(): LifeLogSyncConfig {
        preferences.readConfig()?.let { return it }
        val defaults = LifeLogSyncConfig.default()
        preferences.saveConfig(defaults)
        _state.update { it.copy(configured = true) }
        return defaults
    }

    private fun initialState(): LifeLogSyncUiState {
        val configured = preferences.readConfig() != null
        return LifeLogSyncUiState(
            configured = configured,
            lastSyncedAt = preferences.lastSyncedAt,
        )
    }

    private fun syncErrorMessage(error: Throwable): String = when (error) {
        is IllegalStateException -> error.message ?: "Sync is not configured"
        is UnknownHostException -> "Cannot reach sync server (DNS)"
        is ConnectException -> "Cannot connect to sync server"
        is SSLException -> "TLS error talking to sync server"
        is ClientRequestException -> "Sync unauthorized — check username/password"
        is ServerResponseException -> "Sync server error (${error.response.status.value})"
        else -> error.message ?: "Sync failed"
    }
}
