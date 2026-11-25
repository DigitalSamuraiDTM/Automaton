package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncConflictException
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.InvalidResponse
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerManagedByIntegration
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.TeamAccessDenied
import com.digitalsamurai.automaton.grabber.representation.exception.common.UserActorRequired
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DuplicateMockIdException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.MockUsedInTestsException
import com.digitalsamurai.automaton.grabber.representation.exception.openapi.InvalidDocumentException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DuplicateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.HttpRequestHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.ResponseHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DuplicateServerException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.ServerHasRequestsException
import com.digitalsamurai.automaton.saas.contracts.ErrorResponseDto
import io.ktor.http.HttpStatusCode

/**
 * Maps a typed domain error to a stable HTTP error envelope.
 *
 * @return HTTP status and serializable error body.
 */
internal fun AutomatonGrabberException.toHttpError(): Pair<HttpStatusCode, ErrorResponseDto> {
    val status = when (this) {
        is ServerNotFound,
        is HttpRequestNotFound,
        is ResponseNotFound,
        is MockNotFound,
        -> HttpStatusCode.NotFound

        is TeamAccessDenied,
        is UserActorRequired,
        is ServerManagedByIntegration,
        -> HttpStatusCode.Forbidden

        is DuplicateServerException,
        is DuplicateHttpRequestException,
        is DuplicateMockIdException,
        is ServerHasRequestsException,
        is HttpRequestHasMocksException,
        is ResponseHasMocksException,
        is MockUsedInTestsException,
        is ServerConcurrentModification,
        is HttpRequestConcurrentModification,
        is ResponseConcurrentModification,
        is MockConcurrentModification,
        is SyncConflictException,
        -> HttpStatusCode.Conflict

        is InvalidResponse,
        is InvalidDocumentException,
        -> HttpStatusCode.UnprocessableEntity

        else -> HttpStatusCode.InternalServerError
    }
    val details = when (this) {
        is InvalidResponse -> details
        is InvalidDocumentException -> listOfNotNull(cause?.message)
        else -> emptyList()
    }
    val message = if (status == HttpStatusCode.InternalServerError) {
        "Grabber operation failed"
    } else {
        message ?: this::class.simpleName.orEmpty()
    }
    return status to ErrorResponseDto(
        code = this::class.simpleName ?: "GrabberException",
        message = message,
        details = details,
    )
}
