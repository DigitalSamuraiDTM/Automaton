package com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import io.ktor.server.response.respond
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateServer
import com.digitalsamurai.automaton.saas.contracts.ServerDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.post

/**
 * Registers server deactivation with cascading child status changes.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deactivateServer(context: GrabberRestContext) {
    post("/servers/deactivate") {
        val request = DeactivateServerRequestDto(url = requiredQuery("url"))
        val server = context.grabber.servers.deactivateServer(
            DeactivateServer(request.url),
            context.metadata.user,
        )
        call.respond(server.toDto())
    }
}

public data class DeactivateServerRequestDto(
    val url: String,
)

public typealias DeactivateServerResponseDto = ServerDto
