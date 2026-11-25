package com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.DeleteServer
import com.digitalsamurai.automaton.saas.contracts.ServerDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete

/**
 * Registers deletion of a manually managed server without requests.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deleteServer(context: GrabberRestContext) {
    delete("/servers") {
        val request = DeleteServerRequestDto(url = requiredQuery("url"))
        respondResult(
            context.grabber.servers.deleteServer(DeleteServer(request.url), context.metadata.user),
        ) { it.toDto() }
    }
}

public data class DeleteServerRequestDto(
    val url: String,
)

public typealias DeleteServerResponseDto = ServerDto
