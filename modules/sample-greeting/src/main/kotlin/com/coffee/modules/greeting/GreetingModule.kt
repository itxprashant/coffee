package com.coffee.modules.greeting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.ModuleSource

/** Sample dynamic module. Build with `./gradlew :modules:sample-greeting:exportCoffeeModule`. */
class GreetingModule : FeatureModule {
    override val manifest = ModuleManifest(
        id = "sample-greeting",
        title = "Greeting",
        tagline = "A warm hello, loaded at runtime",
        icon = Icons.Rounded.WavingHand,
        accent = ModuleAccent.HONEY,
        source = ModuleSource.DYNAMIC,
    )

    @Composable
    override fun Screen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Hello from a dynamic module",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "This screen was loaded with DexClassLoader. No app rebuild required.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
