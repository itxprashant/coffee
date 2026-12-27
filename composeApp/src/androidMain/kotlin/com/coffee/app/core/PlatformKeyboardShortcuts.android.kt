package com.coffee.app.core

import androidx.compose.ui.Modifier

actual fun Modifier.onCtrlEnterSubmit(enabled: Boolean, onSubmit: () -> Unit): Modifier = this
