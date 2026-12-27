package com.coffee.app.module

import kotlinx.serialization.Serializable

/**
 * Sidecar metadata shipped with a dynamic module bundle.
 * Place as `manifest.json` next to `module.jar` under the modules directory.
 */
@Serializable
data class ModuleInstallManifest(
    val id: String,
    val entryClass: String,
    val apiVersion: Int = MODULE_API_VERSION,
    val title: String = "",
    val tagline: String = "",
    val version: String = "1.0.0",
    val accent: String = "HONEY",
)
