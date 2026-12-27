package com.coffee.app.features.diary

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.core.PlatformDatePicker
import com.coffee.app.core.todayDate
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.components.CoffeeFab
import com.coffee.app.design.components.EmptyState
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LifeLogTimelineScreen(
    repo: DiaryRepository,
    sync: LifeLogSyncController,
    onNewEntry: () -> Unit,
    onOpenEntry: (JournalEntry) -> Unit,
) {
    var filter by remember { mutableStateOf(LifeLogFilter()) }
    var quickDraft by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showSyncSettings by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()
    val syncState by sync.state.collectAsState()

    val entriesFlow = remember(filter) { repo.observeFiltered(filter) }
    val tagsFlow = remember { repo.observeDistinctTags() }
    val entries by entriesFlow.collectAsState(initial = emptyList())
    val allTags by tagsFlow.collectAsState(initial = emptyList())
    val grouped = remember(entries) { groupEntriesByDate(entries) }

    androidx.compose.runtime.LaunchedEffect(entries, selectionMode) {
        selectedIds = selectedIds.intersect(entries.map { it.id }.toSet())
        if (selectionMode && entries.isEmpty()) {
            selectionMode = false
            selectedIds = emptySet()
        }
    }

    if (showDatePicker) {
        PlatformDatePicker(
            initialDate = (filter.dateRange as? DateRange.OnDate)?.iso?.let {
                try {
                    kotlinx.datetime.LocalDate.parse(it)
                } catch (_: Exception) {
                    todayDate()
                }
            } ?: todayDate(),
            onSelect = { date ->
                filter = filter.copy(dateRange = DateRange.OnDate(date.toString()), tag = null)
            },
            onDismiss = { showDatePicker = false },
        )
    }

    LifeLogSyncSettingsDialog(
        visible = showSyncSettings,
        initial = sync.readConfig(),
        onDismiss = { showSyncSettings = false },
        onSave = { config ->
            sync.saveConfig(config)
            scope.launch { sync.syncNow(fullPull = true) }
        },
        onClear = sync::clearConfig,
    )

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            stickyHeader {
                LifeLogHeaderPanel(
                    filter = filter,
                    entryCount = entries.size,
                    quickDraft = quickDraft,
                    onQuickDraftChange = { quickDraft = it },
                    onQuickSubmit = {
                        val body = quickDraft
                        scope.launch {
                            repo.quickLog(body)
                            quickDraft = ""
                            sync.syncNow(fullPull = true)
                        }
                    },
                    onDateSelect = { selected ->
                        filter = filter.copy(dateRange = selected, tag = null)
                    },
                    onPickDate = { showDatePicker = true },
                    onTagSelect = { tag -> filter = filter.copy(tag = tag) },
                    tags = allTags,
                    syncStatus = syncStatusLabel(syncState),
                    onSyncClick = { scope.launch { sync.syncNow(fullPull = true) } },
                    onSyncSettingsClick = { showSyncSettings = true },
                    syncEnabled = syncState.configured,
                    syncing = syncState.syncing,
                    selectionMode = selectionMode,
                    selectedCount = selectedIds.size,
                    canSelect = entries.isNotEmpty(),
                    onEnterSelection = {
                        selectionMode = true
                        selectedIds = emptySet()
                    },
                    onExitSelection = {
                        selectionMode = false
                        selectedIds = emptySet()
                    },
                    onSelectAll = { selectedIds = entries.map { it.id }.toSet() },
                    onDeleteSelected = {
                        val ids = selectedIds.toList()
                        scope.launch {
                            repo.deleteMany(ids)
                            selectionMode = false
                            selectedIds = emptySet()
                            sync.syncNow(fullPull = false)
                        }
                    },
                )
            }

            if (entries.isEmpty()) {
                item(key = "empty") {
                    val (title, message) = emptyStateCopy(filter)
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = title,
                        message = message,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            } else {
                grouped.forEach { (date, dayEntries) ->
                    item(key = "day-$date") {
                        LifeLogDaySection(
                            date = date,
                            entries = dayEntries,
                            selectionMode = selectionMode,
                            selectedIds = selectedIds,
                            onToggleSelect = { entryId ->
                                selectedIds = if (entryId in selectedIds) {
                                    selectedIds - entryId
                                } else {
                                    selectedIds + entryId
                                }
                            },
                            onOpenEntry = onOpenEntry,
                        )
                    }
                }
            }
        }

        if (!selectionMode) {
            CoffeeFab(
                text = "New entry",
                icon = Icons.Rounded.Add,
                onClick = { onNewEntry() },
                modifier = Modifier.align(Alignment.BottomEnd).padding(CoffeeSpacing.screenHorizontal),
            )
        }
    }
}

private fun syncStatusLabel(state: LifeLogSyncUiState): String? = when {
    state.error != null -> state.error
    state.syncing -> "Syncing…"
    !state.configured -> "Sync not configured"
    state.lastPulledCount > 0 && state.lastSyncedAt != null ->
        "Synced ${com.coffee.app.core.formatTime(state.lastSyncedAt)} · ${state.lastPulledCount} entries"
    state.lastSyncedAt != null -> "Synced ${com.coffee.app.core.formatTime(state.lastSyncedAt)}"
    else -> "Ready to sync"
}
