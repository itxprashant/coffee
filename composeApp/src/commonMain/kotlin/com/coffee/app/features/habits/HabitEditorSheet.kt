package com.coffee.app.features.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.design.components.CoffeeChip
import com.coffee.app.design.components.CoffeeChipRow
import com.coffee.app.design.components.CoffeePrimaryButton
import com.coffee.app.design.components.CoffeeTextField

private val weekdayOptions = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
    7 to "Sun",
)

@Composable
fun HabitEditorSheet(
    visible: Boolean,
    habit: Habit?,
    onDismiss: () -> Unit,
    onSave: (name: String, scheduleType: HabitScheduleType, scheduleDays: Set<Int>) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    if (!visible) return

    var name by remember(habit) { mutableStateOf(habit?.name.orEmpty()) }
    var scheduleType by remember(habit) {
        mutableStateOf(habit?.scheduleType ?: HabitScheduleType.DAILY)
    }
    var scheduleDays by remember(habit) {
        mutableStateOf(habit?.scheduleDays ?: emptySet())
    }

    val canSave = name.trim().isNotEmpty() &&
        (scheduleType == HabitScheduleType.DAILY || scheduleDays.isNotEmpty())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (habit == null) "New habit" else "Edit habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CoffeeTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    singleLine = true,
                )
                Text(
                    "Schedule",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CoffeeChipRow {
                    CoffeeChip(
                        label = "Every day",
                        selected = scheduleType == HabitScheduleType.DAILY,
                        onClick = {
                            scheduleType = HabitScheduleType.DAILY
                            scheduleDays = emptySet()
                        },
                    )
                    CoffeeChip(
                        label = "Specific days",
                        selected = scheduleType == HabitScheduleType.WEEKDAYS,
                        onClick = { scheduleType = HabitScheduleType.WEEKDAYS },
                    )
                }
                if (scheduleType == HabitScheduleType.WEEKDAYS) {
                    CoffeeChipRow {
                        weekdayOptions.forEach { (day, label) ->
                            CoffeeChip(
                                label = label,
                                selected = day in scheduleDays,
                                onClick = {
                                    scheduleDays = if (day in scheduleDays) {
                                        scheduleDays - day
                                    } else {
                                        scheduleDays + day
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            CoffeePrimaryButton(
                text = "Save",
                onClick = { onSave(name.trim(), scheduleType, scheduleDays) },
                enabled = canSave,
            )
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
