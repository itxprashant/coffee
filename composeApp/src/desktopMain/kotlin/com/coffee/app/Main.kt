package com.coffee.app

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.coffee.app.module.DesktopWindowHolder
import com.coffee.app.navigation.DesktopApp
import com.coffee.app.navigation.rememberDesktopDatabase

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(1180.dp, 820.dp))

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Coffee",
    ) {
        window.minimumSize = java.awt.Dimension(940, 640)
        DesktopWindowHolder.window = window
        val database = rememberDesktopDatabase()
        DesktopApp(database = database, awtWindow = window)
    }
}
