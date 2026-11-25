package com.digitalsamurai.automaton.grabber.frontend.saas.routes.health

import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.Serializable

/**
 * Registers the application health check.
 *
 * @return Unit after the route is registered.
 */
internal fun Route.health() {
    get("/health") {
        call.respond(HealthResponseDto(status = "OK"))
    }
}

@Serializable
public data class HealthResponseDto(
    val status: String,
)
