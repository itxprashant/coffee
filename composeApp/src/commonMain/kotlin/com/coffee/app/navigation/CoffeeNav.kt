package com.coffee.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector, val moduleId: String?) {
    HOME("Home", Icons.Rounded.Home, null),
    DIARY("Life Log", Icons.Rounded.AutoStories, "diary"),
    TASKS("Tasks", Icons.Rounded.TaskAlt, "todo"),
    HABITS("Habits", Icons.Rounded.Loop, "habits"),
    READING("Reading", Icons.AutoMirrored.Rounded.MenuBook, "reading"),
    MODULES("Modules", Icons.Rounded.GridView, null),
}

// Lightweight navigation: a selected bottom tab plus a stack of opened module ids
// layered on top (used when opening a module from Home or the catalog).
class CoffeeNav {
    var tab by mutableStateOf(Tab.HOME)
        private set

    val moduleStack: SnapshotStateList<String> = mutableStateListOf()

    val hasOverlay: Boolean get() = moduleStack.isNotEmpty()

    fun selectTab(target: Tab) {
        moduleStack.clear()
        tab = target
    }

    fun openModule(id: String) {
        moduleStack.add(id)
    }

    fun back(): Boolean {
        if (moduleStack.isNotEmpty()) {
            moduleStack.removeAt(moduleStack.lastIndex)
            return true
        }
        return false
    }
}
