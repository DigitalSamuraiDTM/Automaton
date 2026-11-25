package com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredHttpMethod
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDomain
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.request.UpdateHttpRequest
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable

/**
 * Registers HTTP request mutation by its business key.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.updateHttpRequest(context: GrabberRestContext) {
    put("/requests") {
        val query = UpdateHttpRequestQueryDto(
            serverUrl = requiredQuery("serverUrl"),
            path = requiredQuery("path"),
            type = requiredHttpMethod(),
        )
        val body = call.receive<UpdateHttpRequestRequestDto>()
        val command = UpdateHttpRequest(
            serverUrl = query.serverUrl,
            path = query.path,
            type = HttpRequestType.valueOf(query.type.name),
            request = body.request.toDomain(),
        )
        respondResult(
            context.grabber.request.updateHttpRequest(command, context.metadata.user),
        ) { it.toDto() }
    }
}

public data class UpdateHttpRequestQueryDto(
    val serverUrl: String,
    val path: String,
    val type: HttpMethodDto,
)

@Serializable
public data class UpdateHttpRequestRequestDto(
    val request: HttpRequestDto,
)

public typealias UpdateHttpRequestResponseDto = HttpRequestDto
