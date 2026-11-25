package com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requiredQuery
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDomain
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.saas.contracts.MockDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseDataDto
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable

/**
 * Registers mock mutation with optimistic version checking.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.updateMock(context: GrabberRestContext) {
    put("/mocks") {
        val query = UpdateMockQueryDto(id = requiredQuery("id"))
        val command = call.receive<UpdateMockRequestDto>().toDomain(query.id)
        respondResult(context.grabber.mocks.updateMock(command, context.metadata.user)) { it.toDto() }
    }
}

public data class UpdateMockQueryDto(
    val id: String,
)

@Serializable
public data class UpdateMockRequestDto(
    val responseId: String,
    val version: Long,
    val name: String,
    val description: String? = null,
    val responseData: MockResponseDataDto,
)

public typealias UpdateMockResponseDto = MockDto
