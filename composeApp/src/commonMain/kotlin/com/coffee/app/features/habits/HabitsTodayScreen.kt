package com.coffee.app.features.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coffee.app.core.todayDate
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.CoffeeTheme
import com.coffee.app.design.components.CoffeeListRow
import com.coffee.app.design.components.CoffeeTopBar
import com.coffee.app.design.components.EmptyState
import com.coffee.app.design.components.SectionBand
import com.coffee.app.features.diary.LifeLogSyncController
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitsTodayScreen(
    repo: HabitRepository,
    sync: LifeLogSyncController,
) {
    val scope = rememberCoroutineScope()
    val todayItems by repo.observeDueToday().collectAsState(initial = emptyList())
    val allHabits by repo.observeActiveHabits().collectAsState(initial = emptyList())
    val rhythmByHabit by repo.observeAllRhythms(windowDays = 7).collectAsState(initial = emptyMap())
    var editorVisible by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var rhythmHabit by remember { mutableStateOf<Habit?>(null) }

    val doneCount = todayItems.count { it.completed }
    val subtitle = when {
        todayItems.isEmpty() -> "Nothing scheduled today"
        doneCount == todayItems.size -> "All done for today"
        else -> "$doneCount of ${todayItems.size} today"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CoffeeSpacing.screenBottom),
    ) {
        stickyHeader {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
            ) {
                CoffeeTopBar(
                    title = "Habits",
                    subtitle = subtitle,
                    actions = {
                        IconButton(onClick = {
                            editingHabit = null
                            editorVisible = true
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add habit")
                        }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (todayItems.isEmpty() && allHabits.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Loop,
                    title = "No habits yet",
                    message = "Add a gentle daily rhythm — check in and watch it grow.",
                )
            }
        } else {
            if (todayItems.isNotEmpty()) {
                item { SectionBand(title = "Today", count = todayItems.size) }
                itemsIndexed(todayItems, key = { _, item -> item.habit.id }) { index, item ->
                    HabitTodayRow(
                        item = item,
                        rhythmStats = rhythmByHabit[item.habit.id],
                        showDivider = index < todayItems.lastIndex,
                        onToggle = {
                            scope.launch {
                                repo.toggleCompletion(item.habit.id)
                                sync.syncNow(fullPull = false)
                            }
                        },
                        onOpenRhythm = { rhythmHabit = item.habit },
                    )
                }
            } else {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Loop,
                        title = "Rest day",
                        message = "No habits scheduled for ${todayDate()}. Enjoy the pause.",
                    )
                }
            }

            val notDueToday = allHabits.filter { habit ->
                todayItems.none { it.habit.id == habit.id }
            }
            if (notDueToday.isNotEmpty()) {
                item { SectionBand(title = "Other habits", count = notDueToday.size) }
                itemsIndexed(notDueToday, key = { _, habit -> habit.id }) { index, habit ->
                    CoffeeListRow(
                        onClick = { rhythmHabit = habit },
                        showDivider = index < notDueToday.lastIndex,
                    ) {
                        Text(
                            habit.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            scheduleLabel(habit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        HabitRhythmStrip(
                            stats = rhythmByHabit[habit.id],
                        )
                    }
                }
            }
        }
    }

    HabitRhythmSheet(
        habit = rhythmHabit,
        repo = repo,
        onDismiss = { rhythmHabit = null },
        onEdit = { habit ->
            rhythmHabit = null
            editingHabit = habit
            editorVisible = true
        },
    )

    HabitEditorSheet(
        visible = editorVisible,
        habit = editingHabit,
        onDismiss = {
            editorVisible = false
            editingHabit = null
        },
        onSave = { name, scheduleType, scheduleDays ->
            scope.launch {
                repo.save(
                    name = name,
                    scheduleType = scheduleType,
                    scheduleDays = scheduleDays,
                    existingId = editingHabit?.id,
                )
                sync.syncNow(fullPull = false)
            }
            editorVisible = false
            editingHabit = null
        },
        onDelete = editingHabit?.let { habit ->
            {
                scope.launch {
                    repo.delete(habit.id)
                    sync.syncNow(fullPull = false)
                }
                editorVisible = false
                editingHabit = null
            }
        },
    )
}

@Composable
private fun HabitTodayRow(
    item: HabitTodayItem,
    rhythmStats: HabitRhythmStats?,
    showDivider: Boolean,
    onToggle: () -> Unit,
    onOpenRhythm: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CoffeeSpacing.listRowHorizontal,
                    vertical = CoffeeSpacing.listRowVertical,
                ),
            verticalAlignment = Alignment.Top,
        ) {
            HabitCheck(done = item.completed, onToggle = onToggle)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
                    .clickable(onClick = onOpenRhythm),
            ) {
                Text(
                    item.habit.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (item.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    scheduleLabel(item.habit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                HabitRhythmStrip(stats = rhythmStats)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = CoffeeSpacing.listRowHorizontal),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
private fun HabitCheck(done: Boolean, onToggle: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (done) CoffeeTheme.colors.success else Color.Transparent,
        animationSpec = tween(200),
        label = "habitCheckFill",
    )
    val border = if (done) CoffeeTheme.colors.success else MaterialTheme.colorScheme.outline
    androidx.compose.material3.Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(CoffeeRadius.xs),
        color = container,
        border = BorderStroke(1.5.dp, border),
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            AnimatedVisibility(visible = done, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = CoffeeTheme.colors.onSuccess,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
