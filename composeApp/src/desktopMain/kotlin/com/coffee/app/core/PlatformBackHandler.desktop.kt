package com.coffee.app.core

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Desktop navigation is driven by the persistent sidebar; there is no
    // system back gesture to intercept.
}
