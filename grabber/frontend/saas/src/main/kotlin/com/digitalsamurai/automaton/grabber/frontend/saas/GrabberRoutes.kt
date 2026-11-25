package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileFrontend
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.health.health
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.addMock
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.deactivateMock
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.deleteMock
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.updateMock
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.openapi.syncOpenApi
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.addHttpRequest
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.deactivateHttpRequest
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.deleteHttpRequest
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.updateHttpRequest
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers.addServer
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers.deactivateServer
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers.deleteServer
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.tree.getTree
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import com.digitalsamurai.automaton.saas.contracts.ErrorResponseDto
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json

public class GrabberRestMetadata(
    public val user: SaaSMongoStorageMeta = SaaSMongoStorageMeta(
        teamId = "mvp",
        actor = SaaSActorMeta.User("mvp-user"),
    ),
    public val openApiSync: SaaSMongoStorageMeta = SaaSMongoStorageMeta(
        teamId = "mvp",
        actor = SaaSActorMeta.Integration("openapi-upload"),
        sourceRevision = "rest-upload",
    ),
)

/**
 * Installs the MVP REST adapter over the existing Grabber domain API.
 *
 * @param grabber configured MongoDB-backed Grabber.
 * @param metadata fixed server-side operation metadata; never accepted from HTTP clients.
 * @return Unit after routes and error handling are installed.
 */
internal fun Application.automatonGrabberRest(
    grabber: AutomatonGrabber<SaaSMongoStorageMeta>,
    metadata: GrabberRestMetadata = GrabberRestMetadata(),
) {
    val context = GrabberRestContext(grabber, metadata, OpenApiFileFrontend(grabber))
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            },
        )
    }
    install(StatusPages) {
        exception<AutomatonGrabberException> { call, exception ->
            val (status, error) = exception.toHttpError()
            if (status == HttpStatusCode.InternalServerError) {
                this@automatonGrabberRest.log.error("Grabber REST request failure", exception)
            }
            call.respond(status, error)
        }
        exception<IllegalArgumentException> { call, exception ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponseDto("BAD_REQUEST", exception.message ?: "Invalid request"),
            )
        }
        exception<ContentTransformationException> { call, exception ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponseDto("INVALID_JSON", exception.message ?: "Invalid JSON body"),
            )
        }
        exception<Throwable> { call, exception ->
            if (exception is java.util.concurrent.CancellationException) throw exception
            this@automatonGrabberRest.log.error("Unhandled REST request failure", exception)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponseDto("INTERNAL_ERROR", "Internal server error"),
            )
        }
    }
    routing {
        health()
        route("/api/v1") {
            getTree(context)
            syncOpenApi(context)
            addServer(context)
            deleteServer(context)
            deactivateServer(context)
            addHttpRequest(context)
            updateHttpRequest(context)
            deleteHttpRequest(context)
            deactivateHttpRequest(context)
            addMock(context)
            updateMock(context)
            deactivateMock(context)
            deleteMock(context)
        }
    }
}
