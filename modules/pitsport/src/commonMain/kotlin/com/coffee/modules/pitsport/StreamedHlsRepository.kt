package com.coffee.modules.pitsport

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class StreamedHlsRepository(
    private val gatewayBase: () -> String,
    private val client: HttpClient = createStreamedHttpClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun resolveRelayUrl(embedUrl: String, retries: Int = 2): String {
        val trimmed = embedUrl.trim()
        require(trimmed.isNotEmpty()) { "Missing embed URL" }

        val endpoint = "${gatewayBase().trimEnd('/')}/api/stream"
        var lastError: Exception? = null

        for (attempt in 0 until retries) {
            try {
                val response = client.post(endpoint) {
                    contentType(ContentType.Application.Json)
                    setBody(ResolveRequest(url = trimmed))
                }
                val text = response.bodyAsText()
                if (response.status != HttpStatusCode.OK) {
                    throw PitSportException(parseError(text, response.status.value))
                }

                val payload = json.decodeFromString<StreamedHlsResolveResponse>(text)
                if (!payload.ok) {
                    throw PitSportException(payload.error ?: "Stream resolve failed (${payload.stage ?: "unknown"})")
                }
                val relay = payload.relay?.trim().orEmpty()
                if (relay.isBlank()) {
                    throw PitSportException("Resolver returned no playback URL")
                }
                return relay
            } catch (e: PitSportException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt == retries - 1) break
                delay(1_000L * (attempt + 1))
            }
        }
        throw lastError ?: PitSportException("Could not resolve stream")
    }

    private fun parseError(body: String, status: Int): String = when {
        body.contains("<html", ignoreCase = true) -> "Stream resolve error ($status)"
        body.isNotBlank() -> runCatching {
            json.decodeFromString<StreamedHlsResolveResponse>(body).error
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: body.take(200)
        else -> "Stream resolve failed ($status)"
    }

    @Serializable
    private data class ResolveRequest(val url: String)
}

@Serializable
internal data class StreamedHlsResolveResponse(
    val ok: Boolean = false,
    val relay: String? = null,
    val error: String? = null,
    val stage: String? = null,
    val title: String? = null,
)
