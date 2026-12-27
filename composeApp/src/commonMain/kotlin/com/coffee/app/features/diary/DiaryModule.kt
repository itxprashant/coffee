package com.coffee.app.features.diary

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coffee.app.core.formatDateTime
import com.coffee.app.design.components.HomeGlanceCard
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.toColor
import kotlinx.coroutines.launch

class DiaryModule(
    private val repo: DiaryRepository,
    private val sync: LifeLogSyncController,
) : FeatureModule {
    override val manifest = ModuleManifest(
        id = "diary",
        title = "Life Log",
        tagline = "Everything worth remembering",
        icon = Icons.Rounded.EditNote,
        accent = ModuleAccent.TERRACOTTA,
    )

    @Composable
    override fun Screen() {
        LifeLogScreen(repo, sync)
    }

    @Composable
    override fun HomeGlance(onOpen: () -> Unit) {
        val latestFlow = remember { repo.observeLatest() }
        val latest by latestFlow.collectAsState(initial = null)
        HomeGlanceCard(
            title = "Life Log",
            icon = manifest.icon,
            accent = manifest.accent.toColor(),
            onOpen = onOpen,
        ) {
            val entry = latest
            if (entry == null) {
                Text(
                    "Log something whenever it happens.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    formatDateTime(entry.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    entry.body.ifBlank { "Empty entry" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun LifeLogScreen(repo: DiaryRepository, sync: LifeLogSyncController) {
    var route by remember { mutableStateOf<LifeLogRoute>(LifeLogRoute.Timeline) }
    val scope = rememberCoroutineScope()

    when (val current = route) {
        LifeLogRoute.Timeline -> {
            LifeLogTimelineScreen(
                repo = repo,
                sync = sync,
                onNewEntry = {
                    route = LifeLogRoute.Editor(entryId = null)
                },
                onOpenEntry = { entry ->
                    route = LifeLogRoute.Editor(entryId = entry.id)
                },
            )
        }
        is LifeLogRoute.Editor -> {
            val entryId = current.entryId
            var entry by remember(entryId) { mutableStateOf<JournalEntry?>(null) }
            androidx.compose.runtime.LaunchedEffect(entryId) {
                entry = if (entryId == null) {
                    newJournalEntry()
                } else {
                    repo.get(entryId)
                }
            }
            val loaded = entry
            if (loaded != null) {
                LifeLogEditorScreen(
                    initial = loaded,
                    onSave = { updated ->
                        scope.launch {
                            repo.save(updated)
                            route = LifeLogRoute.Timeline
                            sync.syncNow(fullPull = false)
                        }
                    },
                    onDelete = { deleted ->
                        scope.launch {
                            repo.delete(deleted.id)
                            route = LifeLogRoute.Timeline
                            sync.syncNow(fullPull = false)
                        }
                    },
                    onClose = { route = LifeLogRoute.Timeline },
                )
            }
        }
    }
}
