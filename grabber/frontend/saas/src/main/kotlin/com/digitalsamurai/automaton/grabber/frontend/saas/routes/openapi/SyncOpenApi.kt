package com.digitalsamurai.automaton.grabber.frontend.saas.routes.openapi

import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileInput
import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestContext
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.respondResult
import com.digitalsamurai.automaton.grabber.frontend.saas.toDto
import com.digitalsamurai.automaton.saas.contracts.ApiDiffDto
import io.ktor.server.request.receiveText
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.nio.file.Files

/**
 * Registers OpenAPI YAML or JSON upload and synchronization.
 *
 * @param context shared REST operation dependencies.
 * @return Unit after the route is registered.
 */
internal fun Route.syncOpenApi(context: GrabberRestContext) {
    post("/openapi/sync") {
        val request = SyncOpenApiRequestDto(call.receiveText())
        val file = withContext(Dispatchers.IO) {
            Files.createTempFile("automaton-openapi-", ".yaml").toFile().apply {
                writeText(request.document)
            }
        }
        try {
            val result = context.openApiFrontend.grab(
                OpenApiFileInput(file),
                context.metadata.openApiSync,
            )
            respondResult(result) { it.toDto() }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                Files.deleteIfExists(file.toPath())
            }
        }
    }
}

public data class SyncOpenApiRequestDto(
    val document: String,
)

public typealias SyncOpenApiResponseDto = ApiDiffDto
