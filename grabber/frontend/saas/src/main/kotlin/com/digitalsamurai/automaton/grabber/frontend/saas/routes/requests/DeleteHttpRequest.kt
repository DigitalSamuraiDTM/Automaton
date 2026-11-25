package com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredHttpMethod
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete

/**
 * Registers deletion of an HTTP request without dependent mocks.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deleteHttpRequest(context: GrabberRestContext) {
    delete("/requests") {
        val request = DeleteHttpRequestRequestDto(
            serverUrl = requiredQuery("serverUrl"),
            path = requiredQuery("path"),
            type = requiredHttpMethod(),
        )
        val command = DeleteHttpRequest(
            serverUrl = request.serverUrl,
            path = request.path,
            type = HttpRequestType.valueOf(request.type.name),
        )
        respondResult(
            context.grabber.request.deleteHttpRequest(command, context.metadata.user),
        ) { it.toDto() }
    }
}

public data class DeleteHttpRequestRequestDto(
    val serverUrl: String,
    val path: String,
    val type: HttpMethodDto,
)

public typealias DeleteHttpRequestResponseDto = HttpRequestDto
