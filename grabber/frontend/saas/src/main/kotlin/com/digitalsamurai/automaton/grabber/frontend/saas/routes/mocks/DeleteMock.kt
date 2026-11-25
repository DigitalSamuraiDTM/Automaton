package com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.saas.contracts.MockDto
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete

/**
 * Registers mock deletion with optimistic version checking.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.deleteMock(context: GrabberRestContext) {
    delete("/mocks") {
        val request = DeleteMockRequestDto(
            id = requiredQuery("id"),
            responseId = requiredQuery("responseId"),
            version = requiredQuery("version").toLong(),
        )
        val command = DeleteMock(
            mockId = request.id,
            responseId = request.responseId,
            version = request.version,
        )
        respondResult(
            context.grabber.mocks.deleteMock(command, context.metadata.user),
        ) { it.toDto() }
    }
}

public data class DeleteMockRequestDto(
    val id: String,
    val responseId: String,
    val version: Long,
)

public typealias DeleteMockResponseDto = MockDto
