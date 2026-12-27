package com.coffee.sync

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.basic
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

fun main() {
    val config = ServerConfig.fromEnv()
    val database = Database(
        jdbcUrl = config.jdbcUrl,
        username = config.dbUser,
        password = config.dbPassword,
    )
    Runtime.getRuntime().addShutdownHook(Thread { database.close() })

    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        module(config, database)
    }.start(wait = true)
}

fun Application.module(config: ServerConfig, database: Database) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            },
        )
    }
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "bad request"))
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled error", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("internal error"))
        }
    }
    install(Authentication) {
        basic("sync") {
            validate { credentials ->
                if (credentials.name == config.syncUser && credentials.password == config.syncPass) {
                    UserIdPrincipal(credentials.name)
                } else {
                    null
                }
            }
        }
    }

    routing {
        get("/healthz") {
            call.respond(mapOf("ok" to true))
        }

        authenticate("sync") {
            route("/life-log") {
                get {
                    val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    call.respond(PullResponse(entries = database.pullSince(since)))
                }
                post {
                    val body = call.receive<PushRequest>()
                    call.respond(database.push(body.entries))
                }
            }
            route("/habits") {
                get {
                    val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    call.respond(HabitPullResponse(habits = database.pullHabitsSince(since)))
                }
                post {
                    val body = call.receive<HabitPushRequest>()
                    call.respond(database.pushHabits(body.habits))
                }
            }
            route("/habit-completions") {
                get {
                    val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    call.respond(HabitCompletionPullResponse(completions = database.pullCompletionsSince(since)))
                }
                post {
                    val body = call.receive<HabitCompletionPushRequest>()
                    call.respond(database.pushCompletions(body.completions))
                }
            }
        }
    }
}

data class ServerConfig(
    val port: Int,
    val jdbcUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val syncUser: String,
    val syncPass: String,
) {
    companion object {
        fun fromEnv(): ServerConfig {
            fun required(name: String): String =
                System.getenv(name)?.takeIf { it.isNotBlank() }
                    ?: error("Missing required env var: $name")

            return ServerConfig(
                port = System.getenv("PORT")?.toIntOrNull() ?: 8080,
                jdbcUrl = required("DATABASE_URL"),
                dbUser = required("POSTGRES_USER"),
                dbPassword = required("POSTGRES_PASSWORD"),
                syncUser = required("SYNC_USER"),
                syncPass = required("SYNC_PASS"),
            )
        }
    }
}
