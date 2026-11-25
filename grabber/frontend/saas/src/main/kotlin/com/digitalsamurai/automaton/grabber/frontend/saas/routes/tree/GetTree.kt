package com.digitalsamurai.automaton.grabber.frontend.saas.routes.tree

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.saas.contracts.ApiTreeDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

/**
 * Registers reading of the complete Grabber API tree.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.getTree(context: GrabberRestContext) {
    get("/tree") {
        respondResult(context.grabber.getApi(context.metadata.user)) { it.toDto() }
    }
}

public typealias GetTreeResponseDto = ApiTreeDto
