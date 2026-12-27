package com.coffee.app.sync

import com.coffee.app.features.diary.LifeLogSyncConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class LifeLogSyncApi(config: LifeLogSyncConfig) {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                },
            )
        }
        install(Auth) {
            basic {
                credentials {
                    BasicAuthCredentials(config.username, config.password)
                }
                sendWithoutRequest { true }
            }
        }
        install(DefaultRequest) {
            headers.append(HttpHeaders.Accept, "application/json")
        }
    }

    private val syncBase = config.baseUrl.trimEnd('/')

    suspend fun pull(since: Long): PullResponse =
        client.get("$syncBase/life-log") {
            parameter("since", since)
        }.body()

    suspend fun push(entries: List<LifeLogEntryDto>): PushResponse =
        client.post("$syncBase/life-log") {
            contentType(ContentType.Application.Json)
            setBody(PushRequest(entries = entries))
        }.body()

    suspend fun pullHabits(since: Long): HabitPullResponse =
        client.get("$syncBase/habits") {
            parameter("since", since)
        }.body()

    suspend fun pushHabits(habits: List<HabitDto>): PushResponse =
        client.post("$syncBase/habits") {
            contentType(ContentType.Application.Json)
            setBody(HabitPushRequest(habits = habits))
        }.body()

    suspend fun pullCompletions(since: Long): HabitCompletionPullResponse =
        client.get("$syncBase/habit-completions") {
            parameter("since", since)
        }.body()

    suspend fun pushCompletions(completions: List<HabitCompletionDto>): PushResponse =
        client.post("$syncBase/habit-completions") {
            contentType(ContentType.Application.Json)
            setBody(HabitCompletionPushRequest(completions = completions))
        }.body()

    fun close() {
        client.close()
    }
}
