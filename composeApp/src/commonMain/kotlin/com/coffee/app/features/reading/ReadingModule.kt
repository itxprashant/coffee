package com.coffee.app.features.reading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.CoffeeTheme
import com.coffee.app.design.components.CoffeeChip
import com.coffee.app.design.components.CoffeeChipRow
import com.coffee.app.design.components.CoffeeFab
import com.coffee.app.design.components.CoffeeListRow
import com.coffee.app.design.components.CoffeePrimaryButton
import com.coffee.app.design.components.CoffeeTextButton
import com.coffee.app.design.components.CoffeeTextField
import com.coffee.app.design.components.CoffeeTopBar
import com.coffee.app.design.components.EmptyState
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.toColor

class ReadingModule(private val repo: ReadingRepository) : FeatureModule {
    override val manifest = ModuleManifest(
        id = "reading",
        title = "Reading",
        tagline = "Books and links worth your time",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accent = ModuleAccent.SAGE,
    )

    @Composable
    override fun Screen() {
        ReadingScreen(repo)
    }

    @Composable
    override fun HomeGlance(onOpen: () -> Unit) {
        val reading by repo.observeCurrentlyReading().collectAsState(initial = null)
        com.coffee.app.design.components.HomeGlanceCard(
            title = "Reading",
            icon = manifest.icon,
            accent = manifest.accent.toColor(),
            onOpen = onOpen,
        ) {
            val r = reading
            if (r == null) {
                Text(
                    "Nothing in progress.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                Text(
                    r.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReadingScreen(repo: ReadingRepository) {
    val items by repo.observeAll().collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf<ReadingStatus?>(null) }
    var adding by remember { mutableStateOf(false) }
    val shown = items.filter { filter == null || it.status == filter }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = CoffeeSpacing.screenBottom),
        ) {
            stickyHeader {
                Column(Modifier.fillMaxWidth()) {
                    CoffeeTopBar(
                        title = "Reading",
                        subtitle = if (items.isEmpty()) "Your shelf is empty" else "${items.size} on your shelf",
                    )
                    AnimatedVisibility(
                        visible = adding,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        AddReadingForm(
                            onAdd = { type, title, authorOrUrl, notes, status ->
                                repo.add(type, title, authorOrUrl, notes, status)
                                adding = false
                            },
                            onCancel = { adding = false },
                            modifier = Modifier.padding(horizontal = CoffeeSpacing.screenHorizontal),
                        )
                    }
                    if (items.isNotEmpty()) {
                        CoffeeChipRow(
                            modifier = Modifier.padding(
                                horizontal = CoffeeSpacing.screenHorizontal,
                                vertical = 8.dp,
                            ),
                        ) {
                            CoffeeChip(
                                label = "All",
                                selected = filter == null,
                                onClick = { filter = null },
                            )
                            ReadingStatus.entries.forEach { status ->
                                CoffeeChip(
                                    label = status.label,
                                    selected = filter == status,
                                    onClick = { filter = status },
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (items.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Start your reading list",
                        message = "Add a book or link you want to come back to.",
                    )
                }
            } else if (shown.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "No matches",
                        message = "Try a different filter or add something new.",
                    )
                }
            } else {
                itemsIndexed(shown, key = { _, e -> e.id }) { index, entry ->
                    ReadingListRow(
                        entry = entry,
                        showDivider = index < shown.lastIndex,
                        onCycleStatus = { repo.updateStatus(entry, it) },
                    )
                }
            }
        }

        CoffeeFab(
            text = if (adding) "Close" else "Add",
            icon = if (adding) Icons.Rounded.Close else Icons.Rounded.Add,
            onClick = { adding = !adding },
            modifier = Modifier.align(Alignment.BottomEnd).padding(CoffeeSpacing.screenHorizontal),
        )
    }
}

@Composable
private fun AddReadingForm(
    onAdd: (ReadingType, String, String, String, ReadingStatus) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var type by remember { mutableStateOf(ReadingType.BOOK) }
    var title by remember { mutableStateOf("") }
    var authorOrUrl by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(ReadingStatus.TO_READ) }

    Surface(
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(CoffeeRadius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(CoffeeSpacing.cardPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add to shelf", style = MaterialTheme.typography.titleSmall)
            CoffeeChipRow {
                ReadingType.entries.forEach { option ->
                    CoffeeChip(
                        label = option.label,
                        selected = type == option,
                        onClick = { type = option },
                    )
                }
            }
            CoffeeTextField(value = title, onValueChange = { title = it }, label = "Title", modifier = Modifier.fillMaxWidth())
            CoffeeTextField(
                value = authorOrUrl,
                onValueChange = { authorOrUrl = it },
                label = if (type == ReadingType.BOOK) "Author" else "Link",
                modifier = Modifier.fillMaxWidth(),
            )
            CoffeeTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                placeholder = "Why this one?",
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            CoffeeChipRow {
                ReadingStatus.entries.forEach { option ->
                    CoffeeChip(
                        label = option.label,
                        selected = status == option,
                        onClick = { status = option },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoffeeTextButton("Cancel", onCancel)
                Box(Modifier.weight(1f))
                CoffeePrimaryButton(
                    text = "Add",
                    onClick = {
                        if (title.isNotBlank()) {
                            onAdd(type, title.trim(), authorOrUrl.trim(), notes.trim(), status)
                        }
                    },
                    enabled = title.isNotBlank(),
                )
            }
        }
    }
}

@Composable
private fun ReadingListRow(
    entry: ReadingEntry,
    showDivider: Boolean,
    onCycleStatus: (ReadingStatus) -> Unit,
) {
    val next = when (entry.status) {
        ReadingStatus.TO_READ -> ReadingStatus.READING
        ReadingStatus.READING -> ReadingStatus.DONE
        ReadingStatus.DONE -> ReadingStatus.TO_READ
    }
    CoffeeListRow(onClick = { onCycleStatus(next) }, showDivider = showDivider) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                entry.type.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusPill(entry.status)
        }
        Text(
            entry.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (entry.authorOrUrl.isNotBlank()) {
            Text(
                entry.authorOrUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusPill(status: ReadingStatus) {
    Surface(
        shape = RoundedCornerShape(CoffeeRadius.xs),
        color = statusColor(status),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun statusColor(status: ReadingStatus) = when (status) {
    ReadingStatus.TO_READ -> MaterialTheme.colorScheme.surfaceContainerHighest
    ReadingStatus.READING -> MaterialTheme.colorScheme.primaryContainer
    ReadingStatus.DONE -> CoffeeTheme.colors.successContainer
}
