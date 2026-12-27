package com.coffee.app.features.diary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coffee.app.core.formatDateTime
import com.coffee.app.core.formatTime
import com.coffee.app.core.onCtrlEnterSubmit
import com.coffee.app.core.pretty
import com.coffee.app.core.sectionDateLabel
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.components.CoffeeChip
import com.coffee.app.design.components.CoffeeChipRow
import com.coffee.app.design.components.CoffeeTextButton
import kotlinx.datetime.LocalDate

@Composable
fun LifeLogHeaderPanel(
    filter: LifeLogFilter,
    entryCount: Int,
    quickDraft: String,
    onQuickDraftChange: (String) -> Unit,
    onQuickSubmit: () -> Unit,
    onDateSelect: (DateRange) -> Unit,
    onPickDate: () -> Unit,
    onTagSelect: (String?) -> Unit,
    tags: List<String>,
    syncStatus: String? = null,
    onSyncClick: () -> Unit = {},
    onSyncSettingsClick: () -> Unit = {},
    syncEnabled: Boolean = false,
    syncing: Boolean = false,
    selectionMode: Boolean = false,
    selectedCount: Int = 0,
    canSelect: Boolean = false,
    onEnterSelection: () -> Unit = {},
    onExitSelection: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var filtersExpanded by remember { mutableStateOf(false) }
    val hasExtraFilters = filter.tag != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CoffeeTopBarCompact(
            title = if (selectionMode) "Select entries" else "Life Log",
            subtitle = when {
                selectionMode && selectedCount > 0 -> "$selectedCount selected"
                selectionMode -> "Tap entries to select"
                else -> filterSubtitle(filter, entryCount)
            },
            syncStatus = if (selectionMode) null else syncStatus,
            onSyncClick = onSyncClick,
            onSyncSettingsClick = onSyncSettingsClick,
            syncEnabled = syncEnabled,
            syncing = syncing,
            selectionMode = selectionMode,
            selectedCount = selectedCount,
            canSelect = canSelect,
            onEnterSelection = onEnterSelection,
            onExitSelection = onExitSelection,
            onSelectAll = onSelectAll,
            onDeleteSelected = onDeleteSelected,
        )

        if (!selectionMode) {
            QuickCaptureRow(
                draft = quickDraft,
                onDraftChange = onQuickDraftChange,
                onSubmit = onQuickSubmit,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CoffeeSpacing.screenHorizontal, end = 4.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DateFilterRow(
                dateRange = filter.dateRange,
                onSelect = onDateSelect,
                onPickDate = onPickDate,
                modifier = Modifier.weight(1f),
            )
            if (!selectionMode) {
                IconButton(onClick = { filtersExpanded = !filtersExpanded }) {
                    Icon(
                        Icons.Rounded.FilterList,
                        contentDescription = "Filters",
                        tint = if (hasExtraFilters || filtersExpanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded && !selectionMode,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            FilterPanel(
                selectedTag = filter.tag,
                tags = tags,
                onTagSelect = onTagSelect,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun CoffeeTopBarCompact(
    title: String,
    subtitle: String,
    syncStatus: String? = null,
    onSyncClick: () -> Unit = {},
    onSyncSettingsClick: () -> Unit = {},
    syncEnabled: Boolean = false,
    syncing: Boolean = false,
    selectionMode: Boolean = false,
    selectedCount: Int = 0,
    canSelect: Boolean = false,
    onEnterSelection: () -> Unit = {},
    onExitSelection: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (!syncStatus.isNullOrBlank()) {
                Text(
                    syncStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selectionMode) {
            CoffeeTextButton(
                text = "All",
                onClick = onSelectAll,
            )
            IconButton(
                onClick = onDeleteSelected,
                enabled = selectedCount > 0,
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Delete selected",
                    tint = if (selectedCount > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                )
            }
            IconButton(onClick = onExitSelection) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Cancel selection",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            if (canSelect) {
                IconButton(onClick = onEnterSelection) {
                    Icon(
                        Icons.Rounded.Checklist,
                        contentDescription = "Select entries",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onSyncSettingsClick) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Sync settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onSyncClick, enabled = !syncing) {
                Icon(
                    Icons.Rounded.CloudSync,
                    contentDescription = "Sync now",
                    tint = if (syncEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickCaptureRow(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier
                    .weight(1f)
                    .onCtrlEnterSubmit(
                        enabled = draft.trim().isNotEmpty(),
                        onSubmit = onSubmit,
                    ),
                placeholder = {
                    Text(
                        "Log something…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )

            IconButton(
                onClick = onSubmit,
                enabled = draft.trim().isNotEmpty(),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Log",
                    tint = if (draft.trim().isNotEmpty()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                )
            }
        }
    }
}

@Composable
private fun DateFilterRow(
    dateRange: DateRange,
    onSelect: (DateRange) -> Unit,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val picked = dateRange as? DateRange.OnDate

    CoffeeChipRow(modifier = modifier) {
        CoffeeChip(
            label = "All",
            selected = dateRange is DateRange.All,
            onClick = { onSelect(DateRange.All) },
        )
        CoffeeChip(
            label = "Today",
            selected = dateRange is DateRange.Today,
            onClick = { onSelect(DateRange.Today) },
        )
        CoffeeChip(
            label = "Week",
            selected = dateRange is DateRange.ThisWeek,
            onClick = { onSelect(DateRange.ThisWeek) },
        )
        CoffeeChip(
            label = picked?.iso?.let { prettyDateShort(it) } ?: "Date",
            selected = picked != null,
            onClick = onPickDate,
            icon = Icons.Rounded.CalendarToday,
        )
    }
}

@Composable
private fun FilterPanel(
    selectedTag: String?,
    tags: List<String>,
    onTagSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(
                "Tag",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
            FilterOptionRow(
                label = "All tags",
                selected = selectedTag == null,
                onClick = { onTagSelect(null) },
            )
            tags.forEach { tag ->
                FilterOptionRow(
                    label = "#$tag",
                    selected = selectedTag == tag,
                    onClick = { onTagSelect(if (selectedTag == tag) null else tag) },
                )
            }
        }
    }
}

@Composable
private fun FilterOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leading != null) leading()
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun LifeLogDaySection(
    date: String,
    entries: List<JournalEntry>,
    onOpenEntry: (JournalEntry) -> Unit,
    selectionMode: Boolean = false,
    selectedIds: Set<String> = emptySet(),
    onToggleSelect: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                sectionDateLabel(date),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${entries.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        entries.forEachIndexed { index, entry ->
            TimelineEntryRow(
                entry = entry,
                showConnector = index < entries.lastIndex,
                selectionMode = selectionMode,
                selected = entry.id in selectedIds,
                onToggleSelect = { onToggleSelect(entry.id) },
                onClick = {
                    if (selectionMode) {
                        onToggleSelect(entry.id)
                    } else {
                        onOpenEntry(entry)
                    }
                },
            )
            if (index < entries.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 44.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
fun TimelineEntryRow(
    entry: JournalEntry,
    showConnector: Boolean,
    onClick: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val rowBackground = if (selectionMode && selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.background
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp)
            .height(IntrinsicSize.Min),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(if (selectionMode) 24.dp else 20.dp),
        ) {
            if (selectionMode) {
                Surface(
                    onClick = onToggleSelect,
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier.size(22.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            } else {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                )
            }
            if (showConnector) {
                Box(
                    Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                formatDateTime(entry.createdAt),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (entry.body.isNotBlank()) {
                Text(
                    entry.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (entry.tags.isNotEmpty()) {
                Text(
                    entry.tags.joinToString("  ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

fun JournalEntry.displayTitle(): String = when {
    title.isNotBlank() -> title
    body.isNotBlank() -> body.lineSequence().first().trim()
    else -> "Untitled"
}

fun prettyDate(iso: String): String = try {
    LocalDate.parse(iso).pretty()
} catch (_: Exception) {
    iso
}

private val shortMonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

private fun prettyDateShort(iso: String): String = try {
    val date = LocalDate.parse(iso)
    "${date.dayOfMonth} ${shortMonthNames[date.monthNumber - 1]}"
} catch (_: Exception) {
    iso.take(6)
}

fun filterSubtitle(filter: LifeLogFilter, count: Int): String {
    val countLabel = when (count) {
        0 -> "No entries"
        1 -> "1 entry"
        else -> "$count entries"
    }
    val parts = buildList {
        when (val range = filter.dateRange) {
            DateRange.All -> add("All time")
            DateRange.Today -> add("Today")
            DateRange.ThisWeek -> add("This week")
            is DateRange.OnDate -> add(prettyDate(range.iso))
        }
        filter.tag?.let { add("#$it") }
    }
    return if (parts.isEmpty()) countLabel else "${parts.joinToString(" · ")} · $countLabel"
}

fun emptyStateCopy(filter: LifeLogFilter): Pair<String, String> {
    val title = when {
        filter.dateRange is DateRange.Today -> "Nothing logged today"
        filter.tag != null -> "No entries with tag \"${filter.tag}\""
        filter.dateRange is DateRange.ThisWeek -> "Nothing logged this week"
        filter.dateRange is DateRange.OnDate -> "Nothing on ${prettyDate(filter.dateRange.iso)}"
        else -> "Your life log is empty"
    }
    val message = when {
        filter.dateRange !is DateRange.All || filter.tag != null ->
            "Try a different filter, or log something above."
        else ->
            "Use the bar above to capture a moment. A sentence is plenty."
    }
    return title to message
}

fun groupEntriesByDate(entries: List<JournalEntry>): List<Pair<String, List<JournalEntry>>> =
    entries.groupBy { it.entryDate }
        .toList()
        .sortedByDescending { it.first }
