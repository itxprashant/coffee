package com.coffee.app.features.quotes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coffee.app.design.CoffeeSpacing
import com.coffee.app.design.components.CoffeeListRow
import com.coffee.app.design.components.CoffeeTopBar
import com.coffee.app.design.components.QuoteCard
import com.coffee.app.design.components.QuoteCardCompact
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import kotlinx.coroutines.launch

class QuotesModule(private val repo: QuotesRepository) : FeatureModule {
    override val manifest = ModuleManifest(
        id = "quotes",
        title = "Daily Quotes",
        tagline = "A little warmth, every day",
        icon = Icons.Rounded.FormatQuote,
        accent = ModuleAccent.MOCHA,
    )

    @Composable
    override fun Screen() {
        QuotesScreen(repo)
    }
}

@Composable
private fun QuotesScreen(repo: QuotesRepository) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<Quote?>(null) }
    var all by remember { mutableStateOf<List<Quote>>(emptyList()) }
    val favoriteIds by repo.observeFavoriteIds().collectAsState(initial = emptySet())

    LaunchedEffect(Unit) {
        current = repo.quoteForToday()
        all = repo.all()
    }

    val favorites = all.filter { it.id in favoriteIds }

    Column(Modifier.fillMaxSize()) {
        CoffeeTopBar(title = "Daily Quotes", subtitle = "A little warmth, every day")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CoffeeSpacing.screenHorizontal,
                end = CoffeeSpacing.screenHorizontal,
                bottom = CoffeeSpacing.screenBottom,
            ),
        ) {
            current?.let { q ->
                item {
                    QuoteCard(
                        quote = q.text,
                        author = q.author,
                        isFavorite = q.id in favoriteIds,
                        onToggleFavorite = { repo.setFavorite(q, q.id !in favoriteIds) },
                        onShuffle = { scope.launch { current = repo.random() } },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            "Saved",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                itemsIndexed(favorites, key = { _, q -> q.id }) { index, q ->
                    CoffeeListRow(
                        onClick = null,
                        showDivider = index < favorites.lastIndex,
                    ) {
                        QuoteCardCompact(quote = q.text, author = q.author)
                    }
                }
            }
        }
    }
}
