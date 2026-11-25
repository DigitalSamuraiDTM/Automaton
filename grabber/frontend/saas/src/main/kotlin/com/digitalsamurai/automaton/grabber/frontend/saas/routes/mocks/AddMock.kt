package com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks

import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDomain
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.saas.contracts.MockDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseDataDto
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable

/**
 * Registers mock creation for a concrete API response.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.addMock(context: GrabberRestContext) {
    post("/mocks") {
        val command = call.receive<AddMockRequestDto>().toDomain()
        respondResult(
            result = context.grabber.mocks.addMock(command, context.metadata.user),
            successStatus = HttpStatusCode.Created,
        ) { it.toDto() }
    }
}

@Serializable
public data class AddMockRequestDto(
    val id: String? = null,
    val name: String,
    val description: String? = null,
    val responseData: MockResponseDataDto,
    val responseId: String,
)

public typealias AddMockResponseDto = MockDto
