package com.coffee.modules.pitsport

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

class PitSportRepository(
    private val client: HttpClient = defaultClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchStreams(filter: StreamFeedFilter, retries: Int = 3): List<PitSportStream> {
        val path = when (filter) {
            StreamFeedFilter.All -> "$BASE_URL/v1/streams"
            StreamFeedFilter.Live -> "$BASE_URL/v1/streams/live"
            StreamFeedFilter.Next24h -> "$BASE_URL/v1/streams/24h"
        }
        val response = requestWithRetry(path, retries)
        return response.categories.flatMap { it.toStreams() }
    }

    suspend fun fetchStreamDetail(streamId: String, retries: Int = 3): PitSportFeed {
        val trimmed = streamId.trim()
        require(trimmed.isNotEmpty()) { "Missing stream id" }

        val path = "$BASE_URL/v1/stream/$trimmed"
        val text = getText(path, retries)
        val detail = json.decodeFromString(StreamDetailResponse.serializer(), text)
        if (!detail.success) {
            throw PitSportException("Stream lookup failed")
        }

        val stream = PitSportStream(
            id = trimmed,
            title = detail.title,
            category = detail.title.substringBefore(" - ", detail.title),
            thumbnail = "",
            startTime = 0,
            endTime = 0,
        )
        return PitSportFeed(
            stream = stream,
            feeds = detail.content,
            twitchChat = detail.twitchChat,
        )
    }

    suspend fun resolvePlayback(embedUrl: String, retries: Int = 3): PlaybackSource {
        val slug = embedSlugFromUrl(embedUrl)
            ?: throw PitSportException("Invalid embed link")
        val path = "$EMBED_API_URL/v1/stream/$slug"
        val text = getText(path, retries)
        val response = json.decodeFromString(PushEmbdzStreamResponse.serializer(), text)
        if (!response.success) {
            throw PitSportException(response.error ?: "Stream not available")
        }
        val stream = response.stream ?: throw PitSportException("Stream not available")
        val link = stream.link.takeIf { it.isNotBlank() }
            ?: throw PitSportException("No playback link for this feed")
        return PlaybackSource(
            title = stream.title,
            url = link,
            method = stream.method,
            embedUrl = embedUrl,
        )
    }

    private suspend fun requestWithRetry(url: String, retries: Int): StreamsResponse {
        var lastError: Exception? = null
        for (attempt in 0 until retries) {
            try {
                val text = getText(url, retries = 1)
                return json.decodeFromString(StreamsResponse.serializer(), text)
            } catch (e: PitSportException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt == retries - 1) break
                delay(1_500L * (attempt + 1))
            }
        }
        throw lastError ?: PitSportException("Could not load streams")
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
                delay(1_500L * (attempt + 1))
            }
        }
        throw lastError ?: PitSportException("Request failed")
    }

    private fun httpErrorMessage(status: Int, body: String): String = when {
        status in 500..599 -> "PitSport server error ($status). Try again shortly."
        body.contains("<html", ignoreCase = true) -> "PitSport returned an error ($status)."
        body.isNotBlank() -> body.take(200)
        else -> "Request failed ($status)"
    }

    companion object {
        private const val BASE_URL = "https://api.pitsport.live"
        private const val EMBED_API_URL = "https://api.pushembdz.store"

        fun defaultClient(): HttpClient = HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
            defaultRequest {
                headers.append("User-Agent", "CoffeePitSport/1.0")
                headers.append("Accept", "application/json")
            }
        }
    }
}
