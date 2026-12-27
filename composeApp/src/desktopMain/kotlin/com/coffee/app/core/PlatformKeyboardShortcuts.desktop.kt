package com.coffee.app.core

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

actual fun Modifier.onCtrlEnterSubmit(enabled: Boolean, onSubmit: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (
            enabled &&
            event.type == KeyEventType.KeyDown &&
            event.key == Key.Enter &&
            event.isCtrlPressed
        ) {
            onSubmit()
            true
        } else {
            false
        }
    }
