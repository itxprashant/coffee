package com.coffee.app.features.quotes

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.coffee.app.core.epochDay
import com.coffee.app.core.nowMillis
import com.coffee.app.db.CoffeeDatabase
import com.coffee.app.resources.Res
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class QuotesRepository(
    private val db: CoffeeDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries get() = db.quoteFavoriteQueries
    private val json = Json { ignoreUnknownKeys = true }
    private var cache: List<Quote>? = null

    @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
    suspend fun all(): List<Quote> {
        cache?.let { return it }
        val bytes = Res.readBytes("files/quotes.json")
        val loaded = json.decodeFromString<List<Quote>>(bytes.decodeToString())
        cache = loaded
        return loaded
    }

    // Deterministic quote-of-the-day: same quote all day, rotates each day.
    suspend fun quoteForToday(): Quote {
        val quotes = all()
        if (quotes.isEmpty()) return Quote("Be gentle with yourself.", "Coffee")
        val index = (epochDay().mod(quotes.size.toLong())).toInt()
        return quotes[index]
    }

    suspend fun random(): Quote = all().randomOrNull() ?: quoteForToday()

    fun observeFavoriteIds(): Flow<Set<String>> =
        queries.selectAll().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.quoteId }.toSet() }

    fun setFavorite(quote: Quote, favorite: Boolean) {
        if (favorite) queries.add(quote.id, nowMillis()) else queries.remove(quote.id)
    }
}
