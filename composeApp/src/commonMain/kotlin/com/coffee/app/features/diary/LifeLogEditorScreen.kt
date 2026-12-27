package com.coffee.app.features.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coffee.app.core.PlatformBackHandler
import com.coffee.app.core.PlatformDatePicker
import com.coffee.app.core.combineDateAndTime
import com.coffee.app.core.formatDateTime
import com.coffee.app.core.formatTime24
import com.coffee.app.core.millisToLocalDate
import com.coffee.app.core.nowMillis
import com.coffee.app.design.components.CoffeeFab
import com.coffee.app.design.components.CoffeeTextButton
import com.coffee.app.design.components.CoffeeTextField
import com.coffee.app.design.components.CoffeeTopBar

@Composable
fun LifeLogEditorScreen(
    initial: JournalEntry,
    onSave: (JournalEntry) -> Unit,
    onDelete: (JournalEntry) -> Unit,
    onClose: () -> Unit,
) {
    var body by remember { mutableStateOf(initial.body) }
    var entryAtMillis by remember { mutableStateOf(initial.createdAt) }
    var timeText by remember { mutableStateOf(formatTime24(initial.createdAt)) }
    var tagsText by remember { mutableStateOf(initial.tags.joinToString(", ")) }
    var showDatePicker by remember { mutableStateOf(false) }

    fun current(): JournalEntry {
        val date = millisToLocalDate(entryAtMillis)
        val parsedMillis = combineDateAndTime(date, timeText) ?: entryAtMillis
        return initial.copy(
            title = "",
            body = body.trim(),
            mood = null,
            entryType = LogEntryType.NOTE,
            entryDate = millisToLocalDate(parsedMillis).toString(),
            createdAt = parsedMillis,
            updatedAt = nowMillis(),
            tags = normalizeTags(tagsText),
        )
    }

    PlatformBackHandler(enabled = true) { onClose() }

    if (showDatePicker) {
        PlatformDatePicker(
            initialDate = millisToLocalDate(entryAtMillis),
            onSelect = { date ->
                combineDateAndTime(date, timeText)?.let { entryAtMillis = it }
            },
            onDismiss = { showDatePicker = false },
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CoffeeTopBar(
                title = "Entry",
                subtitle = formatDateTime(entryAtMillis),
                onBack = onClose,
                actions = {
                    if (initial.body.isNotBlank()) {
                        CoffeeTextButton(
                            text = "Delete",
                            onClick = { onDelete(initial) },
                        )
                    }
                },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CoffeeTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = "Entry",
                    placeholder = "What happened?",
                    singleLine = false,
                    minLines = 12,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                EditorDateTimeRow(
                    entryAtMillis = entryAtMillis,
                    timeText = timeText,
                    onDateClick = { showDatePicker = true },
                    onTimeChange = { value ->
                        timeText = value
                        combineDateAndTime(millisToLocalDate(entryAtMillis), value)?.let {
                            entryAtMillis = it
                        }
                    },
                )

                CoffeeTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = "Tags",
                    placeholder = "health, travel, idea",
                    supportingText = "Comma-separated, saved lowercase.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        CoffeeFab(
            text = "Save",
            icon = Icons.Rounded.Check,
            onClick = {
                val entry = current()
                if (entry.body.isNotBlank()) {
                    onSave(entry)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
private fun EditorDateTimeRow(
    entryAtMillis: Long,
    timeText: String,
    onDateClick: () -> Unit,
    onTimeChange: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onDateClick),
            ) {
                Text(
                    "Date & time",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    formatDateTime(entryAtMillis),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            CoffeeTextField(
                value = timeText,
                onValueChange = onTimeChange,
                label = "Time",
                placeholder = "14:30",
                modifier = Modifier.width(112.dp),
            )
        }
    }
}
