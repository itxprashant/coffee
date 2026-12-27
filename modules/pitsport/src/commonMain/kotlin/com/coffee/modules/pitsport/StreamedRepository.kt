package com.coffee.modules.pitsport

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

class StreamedRepository(
    private val apiBase: () -> String = { STREAMED_BASE_URL },
    private val client: HttpClient = createStreamedHttpClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchSports(retries: Int = 3): List<StreamedSport> {
        val text = getText("${apiBase().trimEnd('/')}/api/sports", retries)
        return json.decodeFromString<List<StreamedSport>>(text)
            .sortedBy { it.name.lowercase() }
    }

    suspend fun fetchMatches(
        filter: StreamedMatchFilter,
        sportId: String? = null,
        retries: Int = 3,
    ): List<StreamedMatch> {
        val base = apiBase().trimEnd('/')
        val path = when {
            !sportId.isNullOrBlank() -> "/api/matches/$sportId"
            filter == StreamedMatchFilter.Live -> "/api/matches/live"
            filter == StreamedMatchFilter.Today -> "/api/matches/all-today"
            filter == StreamedMatchFilter.All -> "/api/matches/all"
            else -> "/api/matches/live"
        }
        val text = getText("$base$path", retries)
        return json.decodeFromString<List<StreamedMatchDto>>(text)
            .map { it.toMatch(base) }
            .sortedBy { it.dateMillis }
    }

    suspend fun fetchStreams(
        source: String,
        sourceId: String,
        retries: Int = 3,
    ): List<StreamedStream> {
        val trimmedSource = source.trim()
        val trimmedId = sourceId.trim()
        require(trimmedSource.isNotEmpty() && trimmedId.isNotEmpty()) { "Missing stream source" }

        val path = "${apiBase().trimEnd('/')}/api/stream/$trimmedSource/$trimmedId"
        val text = getText(path, retries)
        return json.decodeFromString<List<StreamedStreamDto>>(text)
            .mapNotNull { it.toStream() }
            .sortedWith(compareByDescending<StreamedStream> { it.hd }.thenBy { it.streamNo })
    }

    suspend fun fetchStreamsForMatch(match: StreamedMatch, retries: Int = 2): List<StreamedStream> {
        if (match.sources.isEmpty()) return emptyList()
        return coroutineScope {
            match.sources.map { ref ->
                async {
                    runCatching { fetchStreams(ref.source, ref.id, retries) }.getOrElse { emptyList() }
                }
            }.awaitAll().flatten().distinctBy { it.embedUrl }
        }
    }

    private suspend fun getText(url: String, retries: Int = 3): String {
        var lastError: Exception? = null
        for (attempt in 0 until retries) {
            try {
                val httpResponse = client.get(url)
                val status = httpResponse.status
                val text = httpResponse.bodyAsText()
                if (status != HttpStatusCode.OK) {
                    throw PitSportException(httpErrorMessage(status.value, text))
                }
                return text
            } catch (e: PitSportException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt == retries - 1) break
                delay(1_000L * (attempt + 1))
            }
        }
        throw lastError ?: PitSportException("Request failed")
    }

    private fun httpErrorMessage(status: Int, body: String): String = when {
        status in 500..599 -> "Streamed server error ($status). Try again shortly."
        body.contains("<html", ignoreCase = true) -> "Streamed returned an error ($status)."
        body.isNotBlank() -> body.take(200)
        else -> "Request failed ($status)"
    }
}
