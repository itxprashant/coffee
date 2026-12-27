package com.coffee.modules.pitsport

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.runtime.Composable
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.ModuleSource

/** Desktop SportsStream module (Streamed.pk). Same id as Android pitsport for store parity. */
class StreamedDesktopModule : FeatureModule {
    override val manifest = ModuleManifest(
        id = "pitsport",
        title = "SportsStream",
        tagline = "Live sports streams from Streamed.pk",
        icon = Icons.Rounded.LiveTv,
        accent = ModuleAccent.TERRACOTTA,
        source = ModuleSource.DYNAMIC,
    )

    @Composable
    override fun Screen() {
        StreamedDesktopScreen()
    }
}
