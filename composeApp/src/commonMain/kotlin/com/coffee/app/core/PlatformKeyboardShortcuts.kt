package com.coffee.app.core

import androidx.compose.ui.Modifier

/** Desktop: Ctrl+Enter submits. Other platforms: no-op. */
expect fun Modifier.onCtrlEnterSubmit(enabled: Boolean, onSubmit: () -> Unit): Modifier
