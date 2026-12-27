package com.coffee.app.core

import androidx.compose.runtime.Composable
import com.coffee.app.module.ModuleHost

/**
 * Returns the platform [ModuleHost] that backs [com.coffee.app.module.LocalModuleHost].
 *
 * Must be called inside a composition so platforms that need it (Android) can register their
 * activity-result launchers.
 */
@Composable
expect fun rememberModuleHost(): ModuleHost
