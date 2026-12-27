package com.coffee.modules.safexpress

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

class SafexpressException(message: String) : Exception(message)

class SafexpressRepository(
    private val client: HttpClient = defaultClient(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchTracking(waybill: String, retries: Int = 3): ShipmentDetails {
        val trimmed = waybill.trim()
        require(trimmed.isNotEmpty()) { "Enter a waybill number" }

        var lastError: Exception? = null

        for (attempt in 0 until retries) {
            try {
                val httpResponse = client.post(TRACKING_URL) {
                    contentType(ContentType.Application.Json)
                    // Raw JSON avoids Ktor ContentNegotiation + dynamic-module classloader issues.
                    setBody("""{"docNo":"$trimmed","docType":"WB"}""")
                }

                val status = httpResponse.status
                val text = httpResponse.bodyAsText()

                if (status != HttpStatusCode.OK) {
                    throw SafexpressException(httpErrorMessage(status.value, text))
                }

                val response = json.decodeFromString(TrackingResponse.serializer(), text)
                val shipment = response.shipment
                    ?: throw SafexpressException("Empty response from Safexpress")

                if (shipment.result != "success") {
                    val message = shipment.message?.takeIf { it.isNotBlank() }
                        ?: shipment.error?.takeIf { it.isNotBlank() }
                        ?: "Tracking lookup failed"
                    throw SafexpressException(message)
                }

                return ShipmentDetails.from(shipment, trimmed)
            } catch (e: SafexpressException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt == retries - 1) break
                delay(2_000L * (attempt + 1))
            }
        }

        throw lastError ?: SafexpressException("Tracking lookup failed")
    }

    private fun httpErrorMessage(status: Int, body: String): String = when {
        status in 500..599 -> "Safexpress server error ($status). Try again in a moment."
        body.contains("<html", ignoreCase = true) -> "Safexpress returned an error ($status)."
        body.isNotBlank() -> body.take(200)
        else -> "Request failed ($status)"
    }

    companion object {
        private const val TRACKING_URL =
            "https://webs.safexpress.com:8443/SafexWaybillTracking/webresources/tracking/all"

        fun defaultClient(): HttpClient = HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }
            defaultRequest {
                headers.append("User-Agent", "SafexpressTrackerBot/1.0")
                headers.append("Accept", "application/json")
            }
        }
    }
}
