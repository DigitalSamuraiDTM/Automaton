package com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import io.ktor.server.response.respond
import com.digitalsamurai.automaton.grabber.frontend.saas.toDomain
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable

/**
 * Registers HTTP request creation on a manually managed server.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.addHttpRequest(context: GrabberRestContext) {
    post("/requests") {
        val request = call.receive<AddHttpRequestRequestDto>()
        val command = AddHttpRequest(
            serverUrl = request.serverUrl,
            request = request.request.toDomain(),
        )
        val addedRequest = context.grabber.request.addHttpRequest(command, context.metadata.user)
        call.respond(HttpStatusCode.Created, addedRequest.toDto())
    }
}

@Serializable
public data class AddHttpRequestRequestDto(
    val serverUrl: String,
    val request: HttpRequestDto,
)

public typealias AddHttpRequestResponseDto = HttpRequestDto
