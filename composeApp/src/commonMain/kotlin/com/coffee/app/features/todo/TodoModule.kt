package com.coffee.app.features.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.coffee.app.core.dueLabel
import com.coffee.app.core.endOfTodayMillis
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.CoffeeTheme
import com.coffee.app.design.components.CoffeeChip
import com.coffee.app.design.components.CoffeeChipRow
import com.coffee.app.design.components.CoffeeListRow
import com.coffee.app.design.components.CoffeeTopBar
import com.coffee.app.design.components.EmptyState
import com.coffee.app.design.components.SectionBand
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.toColor

class TodoModule(private val repo: TodoRepository) : FeatureModule {
    override val manifest = ModuleManifest(
        id = "todo",
        title = "Tasks",
        tagline = "Gentle reminders, one at a time",
        icon = Icons.Rounded.TaskAlt,
        accent = ModuleAccent.HONEY,
    )

    @Composable
    override fun Screen() {
        TodoScreen(repo)
    }

    @Composable
    override fun HomeGlance(onOpen: () -> Unit) {
        val active by repo.observeActive().collectAsState(initial = emptyList())
        com.coffee.app.design.components.HomeGlanceCard(
            title = "Tasks",
            icon = manifest.icon,
            accent = manifest.accent.toColor(),
            onOpen = onOpen,
        ) {
            if (active.isEmpty()) {
                Text(
                    "All clear. Enjoy the calm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            } else {
                active.take(3).forEach { task ->
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (active.size > 3) {
                    Text(
                        "+${active.size - 3} more",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

private enum class QuickDue(val label: String) { NONE("None"), TODAY("Today"), TOMORROW("Tomorrow") }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoScreen(repo: TodoRepository) {
    val todos by repo.observeAll().collectAsState(initial = emptyList())
    var draft by remember { mutableStateOf("") }
    var quickDue by remember { mutableStateOf(QuickDue.NONE) }

    val active = todos.filter { !it.done }
    val done = todos.filter { it.done }
    val endToday = endOfTodayMillis()
    val today = active.filter { it.dueAt == null || it.dueAt <= endToday }
    val upcoming = active.filter { it.dueAt != null && it.dueAt > endToday }

    fun submit() {
        val title = draft.trim()
        if (title.isEmpty()) return
        val due = when (quickDue) {
            QuickDue.NONE -> null
            QuickDue.TODAY -> endToday
            QuickDue.TOMORROW -> endToday + 24L * 60 * 60 * 1000
        }
        repo.add(title = title, dueAt = due)
        draft = ""
        quickDue = QuickDue.NONE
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
                    title = "Tasks",
                    subtitle = if (active.isEmpty()) "All clear for now" else "${active.size} to do",
                )
                AddTaskBar(
                    draft = draft,
                    onDraftChange = { draft = it },
                    quickDue = quickDue,
                    onQuickDue = { quickDue = it },
                    onSubmit = { submit() },
                    modifier = Modifier.padding(horizontal = CoffeeSpacing.screenHorizontal),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (todos.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "Nothing on the list",
                    message = "Add a task above. Checking things off feels good.",
                )
            }
        } else {
            if (today.isNotEmpty()) {
                item { SectionBand(title = "Today", count = today.size) }
                itemsIndexed(today, key = { _, t -> t.id }) { index, task ->
                    TaskListRow(
                        task = task,
                        showDivider = index < today.lastIndex,
                        onToggle = { repo.setDone(task.id, it) },
                    )
                }
            }
            if (upcoming.isNotEmpty()) {
                item { SectionBand(title = "Upcoming", count = upcoming.size) }
                itemsIndexed(upcoming, key = { _, t -> t.id }) { index, task ->
                    TaskListRow(
                        task = task,
                        showDivider = index < upcoming.lastIndex,
                        onToggle = { repo.setDone(task.id, it) },
                    )
                }
            }
            if (done.isNotEmpty()) {
                item { SectionBand(title = "Done", count = done.size) }
                itemsIndexed(done, key = { _, t -> t.id }) { index, task ->
                    TaskListRow(
                        task = task,
                        showDivider = index < done.lastIndex,
                        onToggle = { repo.setDone(task.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTaskBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    quickDue: QuickDue,
    onQuickDue: (QuickDue) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(CoffeeRadius.md),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text("Add a task…", style = MaterialTheme.typography.bodyMedium)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = RoundedCornerShape(CoffeeRadius.sm),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
                IconButton(onClick = onSubmit, enabled = draft.trim().isNotEmpty()) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Add",
                        tint = if (draft.trim().isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    )
                }
            }
        }
        CoffeeChipRow(modifier = Modifier.padding(top = 8.dp)) {
            QuickDue.entries.forEach { option ->
                CoffeeChip(
                    label = option.label,
                    selected = quickDue == option,
                    onClick = { onQuickDue(option) },
                )
            }
        }
    }
}

@Composable
private fun TaskListRow(
    task: TodoItem,
    showDivider: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    CoffeeListRow(
        onClick = { onToggle(!task.done) },
        showDivider = showDivider,
        leading = {
            TaskCheck(done = task.done, onToggle = { onToggle(!task.done) })
        },
    ) {
        Text(
            task.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                textDecoration = if (task.done) TextDecoration.LineThrough else null,
            ),
            color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
        )
        if (task.dueAt != null && !task.done) {
            Text(
                dueLabel(task.dueAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun TaskCheck(done: Boolean, onToggle: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (done) CoffeeTheme.colors.success else Color.Transparent,
        animationSpec = tween(200),
        label = "checkFill",
    )
    val border = if (done) CoffeeTheme.colors.success else MaterialTheme.colorScheme.outline
    Surface(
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
