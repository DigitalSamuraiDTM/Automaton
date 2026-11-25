package com.digitalsamurai.automaton.grabber.frontend.saas.routes

import com.digitalsamurai.automaton.grabber.frontend.saas.toHttpError
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingContext

/**
 * Responds with a mapped success value or the typed domain error envelope.
 *
 * @param result domain operation result.
 * @param successStatus HTTP status for a successful operation.
 * @param mapper domain-to-transport success mapper.
 * @return Unit after the HTTP response is sent.
 */
internal suspend inline fun <T, E : AutomatonGrabberException, reified R : Any> RoutingContext.respondResult(
    result: AutomatonGrabberResult<T, E>,
    successStatus: HttpStatusCode = HttpStatusCode.OK,
    crossinline mapper: (T) -> R,
) {
    when (result) {
        is AutomatonGrabberResult.Success -> call.respond(
            status = successStatus,
            message = mapper(result.value),
        )
        is AutomatonGrabberResult.Failure -> {
            val (status, error) = result.error.toHttpError()
            call.respond(status, error)
        }
    }
}
