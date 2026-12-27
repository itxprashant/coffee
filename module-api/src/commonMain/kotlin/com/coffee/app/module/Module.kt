package com.coffee.app.module

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** Bump when the [FeatureModule] contract changes incompatibly. */
const val MODULE_API_VERSION = 1

enum class ModuleSource {
    BUILTIN,
    DYNAMIC,
}

enum class ModuleAccent { HONEY, TERRACOTTA, SAGE, MOCHA }

data class ModuleManifest(
    val id: String,
    val title: String,
    val tagline: String,
    val icon: ImageVector,
    val accent: ModuleAccent,
    val source: ModuleSource = ModuleSource.BUILTIN,
)

/**
 * Stable contract between the Coffee host and every module (built-in or dynamically loaded).
 * API types must come from the host classloader only; module JARs must not bundle this module.
 */
interface FeatureModule {
    val manifest: ModuleManifest

    @Composable
    fun Screen()

    @Composable
    fun HomeGlance(onOpen: () -> Unit) {
    }
}
