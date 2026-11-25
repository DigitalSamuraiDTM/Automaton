package com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.AddServer
import com.digitalsamurai.automaton.saas.contracts.ServerDto
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable

/**
 * Registers manual server creation.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.addServer(context: GrabberRestContext) {
    post("/servers") {
        val request = call.receive<AddServerRequestDto>()
        respondResult(
            result = context.grabber.servers.addServer(AddServer(request.url), context.metadata.user),
            successStatus = HttpStatusCode.Created,
        ) { it.toDto() }
    }
}

@Serializable
public data class AddServerRequestDto(
    val url: String,
)

public typealias AddServerResponseDto = ServerDto
