package com.coffee.app.features.habits

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.design.components.HomeGlanceCard
import com.coffee.app.features.diary.LifeLogSyncController
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.toColor

class HabitsModule(
    private val repo: HabitRepository,
    private val sync: LifeLogSyncController,
) : FeatureModule {
    override val manifest = ModuleManifest(
        id = "habits",
        title = "Habits",
        tagline = "Gentle daily rhythms",
        icon = Icons.Rounded.Loop,
        accent = ModuleAccent.SAGE,
    )

    @Composable
    override fun Screen() {
        HabitsTodayScreen(repo, sync)
    }

    @Composable
    override fun HomeGlance(onOpen: () -> Unit) {
        val progress by repo.observeTodayProgress().collectAsState(initial = 0 to 0)
        val dueToday by repo.observeDueToday().collectAsState(initial = emptyList())
        val rhythms by repo.observeAllRhythms(windowDays = 7).collectAsState(initial = emptyMap())
        val (done, total) = progress

        val subtitle = remember(progress, dueToday, rhythms) {
            when {
                total == 0 -> "Nothing scheduled today"
                else -> {
                    val bestRhythm = dueToday
                        .mapNotNull { item ->
                            rhythms[item.habit.id]?.currentRhythm
                                ?.takeIf { it > 0 }
                                ?.let { count -> count to item.habit.name }
                        }
                        .maxByOrNull { it.first }
                    when {
                        bestRhythm != null -> "${bestRhythm.first}-day rhythm on ${bestRhythm.second}"
                        done == total -> "All done for today"
                        else -> "$done of $total today"
                    }
                }
            }
        }

        HomeGlanceCard(
            title = "Habits",
            icon = manifest.icon,
            accent = manifest.accent.toColor(),
            onOpen = onOpen,
        ) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
