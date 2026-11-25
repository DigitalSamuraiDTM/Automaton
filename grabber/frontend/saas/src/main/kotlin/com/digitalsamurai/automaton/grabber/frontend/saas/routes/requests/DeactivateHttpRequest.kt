package com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredHttpMethod
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateHttpRequest
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.post

/**
 * Registers HTTP request deactivation with cascading mock deactivation.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deactivateHttpRequest(context: GrabberRestContext) {
    post("/requests/deactivate") {
        val request = DeactivateHttpRequestRequestDto(
            serverUrl = requiredQuery("serverUrl"),
            path = requiredQuery("path"),
            type = requiredHttpMethod(),
        )
        val command = DeactivateHttpRequest(
            serverUrl = request.serverUrl,
            path = request.path,
            type = HttpRequestType.valueOf(request.type.name),
        )
        respondResult(
            context.grabber.request.deactivateHttpRequest(command, context.metadata.user),
        ) { it.toDto() }
    }
}

public data class DeactivateHttpRequestRequestDto(
    val serverUrl: String,
    val path: String,
    val type: HttpMethodDto,
)

public typealias DeactivateHttpRequestResponseDto = HttpRequestDto
