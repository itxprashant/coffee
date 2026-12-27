package com.coffee.app.features.diary

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.coffee.app.design.CoffeeTheme

enum class LogEntryType(val label: String) {
    NOTE("Note"),
    MOMENT("Moment"),
    HEALTH("Health"),
    WORK("Work"),
    TRAVEL("Travel"),
    OTHER("Other"),
    ;

    companion object {
        fun fromName(name: String?): LogEntryType =
            entries.firstOrNull { it.name == name } ?: NOTE
    }
}

@Composable
fun LogEntryType.accentColor(): Color = when (this) {
    LogEntryType.NOTE -> MaterialTheme.colorScheme.primary
    LogEntryType.MOMENT -> CoffeeTheme.colors.terracotta
    LogEntryType.HEALTH -> CoffeeTheme.colors.success
    LogEntryType.WORK -> MaterialTheme.colorScheme.onSurfaceVariant
    LogEntryType.TRAVEL -> CoffeeTheme.colors.honeyDeep
    LogEntryType.OTHER -> MaterialTheme.colorScheme.outline
}
