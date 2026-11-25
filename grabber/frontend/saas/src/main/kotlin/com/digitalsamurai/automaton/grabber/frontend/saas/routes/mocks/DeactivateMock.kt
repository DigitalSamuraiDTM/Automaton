package com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import io.ktor.server.response.respond
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock
import com.digitalsamurai.automaton.saas.contracts.MockDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.post

/**
 * Registers mock deactivation with optimistic version checking.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deactivateMock(context: GrabberRestContext) {
    post("/mocks/deactivate") {
        val request = DeactivateMockRequestDto(
            id = requiredQuery("id"),
            responseId = requiredQuery("responseId"),
            version = requiredQuery("version").toLong(),
        )
        val command = DeactivateMock(
            mockId = request.id,
            responseId = request.responseId,
            version = request.version,
        )
        call.respond(context.grabber.mocks.deactivateMock(command, context.metadata.user).toDto())
    }
}

public data class DeactivateMockRequestDto(
    val id: String,
    val responseId: String,
    val version: Long,
)

public typealias DeactivateMockResponseDto = MockDto
