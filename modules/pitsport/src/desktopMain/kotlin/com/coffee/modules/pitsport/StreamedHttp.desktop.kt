package com.coffee.modules.pitsport

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest

actual fun createStreamedHttpClient(): HttpClient = HttpClient(CIO) {
    install(HttpTimeout) {
        requestTimeoutMillis = 30_000
        connectTimeoutMillis = 30_000
        socketTimeoutMillis = 30_000
    }
    defaultRequest {
        headers.append("User-Agent", "CoffeeSportsStream/1.0")
        headers.append("Accept", "application/json")
    }
}
