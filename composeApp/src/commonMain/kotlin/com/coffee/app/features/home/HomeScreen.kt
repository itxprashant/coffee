package com.coffee.app.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.core.CoffeeAppState
import com.coffee.app.core.ThemeModeState
import com.coffee.app.core.greeting
import com.coffee.app.core.greetingSubtitle
import com.coffee.app.design.CoffeeRadius
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.components.QuoteCard
import com.coffee.app.features.quotes.Quote
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    state: CoffeeAppState,
    onOpenModule: (String) -> Unit,
    themeMode: ThemeModeState? = null,
) {
    val scope = rememberCoroutineScope()
    val quotesRepo = state.quotesRepository
    var quote by remember { mutableStateOf<Quote?>(null) }
    val favoriteIds by quotesRepo.observeFavoriteIds().collectAsState(initial = emptySet())

    LaunchedEffect(Unit) { quote = quotesRepo.quoteForToday() }

    val glanceOrder = listOf("todo", "habits", "reading", "diary")
    val glanceModules = glanceOrder.mapNotNull { state.registry.byId(it) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = CoffeeSpacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    greeting(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    greetingSubtitle(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            themeMode?.let { mode ->
                IconButton(onClick = mode.toggle) {
                    Icon(
                        imageVector = if (mode.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (mode.isDark) "Switch to light theme" else "Switch to dark theme",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        quote?.let { q ->
            QuoteCard(
                quote = q.text,
                author = q.author,
                isFavorite = q.id in favoriteIds,
                onToggleFavorite = { quotesRepo.setFavorite(q, q.id !in favoriteIds) },
                onShuffle = { scope.launch { quote = quotesRepo.random() } },
            )
        }

        if (glanceModules.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CoffeeRadius.lg),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    Text(
                        "Modules",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    glanceModules.forEach { module ->
                        module.HomeGlance(onOpen = { onOpenModule(module.manifest.id) })
                    }
                }
            }
        }

        Spacer(Modifier.padding(bottom = 8.dp))
    }
}
