package com.coffee.app.features.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coffee.app.core.todayDate
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.CoffeeTheme
import com.coffee.app.design.components.CoffeeCard
import com.coffee.app.design.components.CoffeePrimaryButton

private val weekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun HabitRhythmStrip(
    stats: HabitRhythmStats?,
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp,
) {
    val days = stats?.days.orEmpty()
    if (days.isEmpty()) return

    Row(
        modifier = modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { day ->
            HabitRhythmDot(day = day, size = dotSize)
        }
    }
}

@Composable
fun HabitRhythmGrid(
    stats: HabitRhythmStats,
    modifier: Modifier = Modifier,
    dotSize: Dp = 12.dp,
) {
    val weeks = alignToWeekRows(stats.days)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            weekdayLabels.forEach { label ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        weeks.forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (col in 0 until 7) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .size(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        week.getOrNull(col)?.let { day ->
                            HabitRhythmDot(day = day, size = dotSize)
                        }
                    }
                }
            }
        }
    }
}

private fun alignToWeekRows(days: List<HabitRhythmDay>): List<List<HabitRhythmDay?>> {
    if (days.isEmpty()) return emptyList()
    val leading = days.first().date.dayOfWeek.isoDayNumber() - 1
    val padded = List(leading) { null as HabitRhythmDay? } + days.map { it as HabitRhythmDay? }
    return padded
        .chunked(7)
        .map { row ->
            if (row.size < 7) row + List(7 - row.size) { null } else row
        }
}

@Composable
private fun HabitRhythmDot(
    day: HabitRhythmDay,
    size: Dp,
) {
    when {
        !day.due -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .alpha(0.25f),
            )
        }
        day.completed -> {
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = CoffeeTheme.colors.success,
                modifier = Modifier.size(size),
            ) {}
        }
        else -> {
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.size(size),
            ) {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitRhythmSheet(
    habit: Habit?,
    repo: HabitRepository,
    onDismiss: () -> Unit,
    onEdit: (Habit) -> Unit,
) {
    if (habit == null) return

    val stats by repo.observeHabitRhythm(habit.id, windowDays = 28).collectAsState(
        initial = HabitRhythmStats(emptyList(), 0, 0),
    )
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = todayDate()
    val todayPending = stats.days.lastOrNull()?.let { day ->
        day.date == today && day.due && !day.completed
    } == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CoffeeSpacing.screenHorizontal)
                .padding(bottom = CoffeeSpacing.screenBottom),
        ) {
            CoffeeCard(
                modifier = Modifier.fillMaxWidth(),
                container = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                )
                Text(
                    scheduleLabel(habit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                RhythmStat(
                    label = "Current rhythm",
                    value = if (stats.currentRhythm == 0) "—" else "${stats.currentRhythm} days",
                )
                RhythmStat(
                    label = "Best this month",
                    value = if (stats.bestRhythm == 0) "—" else "${stats.bestRhythm} days",
                )
            }

            Text(
                "Last 4 weeks",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )

            HabitRhythmGrid(stats = stats, modifier = Modifier.fillMaxWidth())

            if (todayPending) {
                Text(
                    "Check in today to keep your rhythm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Close")
                }
                CoffeePrimaryButton(
                    text = "Edit habit",
                    onClick = { onEdit(habit) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RhythmStat(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
