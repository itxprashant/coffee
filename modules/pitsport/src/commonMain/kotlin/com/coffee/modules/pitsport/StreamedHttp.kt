package com.coffee.modules.pitsport

import io.ktor.client.HttpClient

internal expect fun createStreamedHttpClient(): HttpClient
