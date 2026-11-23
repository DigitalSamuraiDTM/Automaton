package com.digitalsamurai.automaton.grabber.frontend.openapi.file

import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.openapi.InvalidDocumentException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.representation.runCatching
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta
import io.swagger.parser.OpenAPIParser
import io.swagger.v3.oas.models.OpenAPI
import java.io.File

public class OpenApiFileFrontend<M : AutomatonGrabberStorageMeta>(
    private val grabber: AutomatonGrabber<M>,
) {

    private val parsedApiMapper = ParsedApiMapper()

    /**
     * Reads an OpenAPI JSON or YAML file and synchronizes its mapped representation.
     *
     * @param input file containing the OpenAPI specification.
     * @param meta metadata required by the storage.
     * @return applied diff, a document error or a synchronization error.
     */
    public suspend fun grab(
        input: OpenApiFileInput,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, AutomatonGrabberException> {
        val requestResult = runCatching(
            errorMapper = { InvalidDocumentException(it) },
        ) {
            parsedApiMapper.getParsedApi(parse(input.file))
        }
        return when (requestResult) {
            is AutomatonGrabberResult.Success -> grabber.sync(
                request = SyncApi(parsedApi = requestResult.value),
                meta = meta,
            )
            is AutomatonGrabberResult.Failure -> AutomatonGrabberResult.Failure(requestResult.error)
        }
    }

    /**
     * Parses an OpenAPI document into the Swagger Parser model.
     *
     * @param file source document.
     * @return parsed OpenAPI model.
     */
    private fun parse(file: File): OpenAPI {
        val result = OpenAPIParser().readLocation(file.absolutePath, null, null)
        result.messages.forEach { message ->
            System.err.println("OpenAPI parser: $message")
        }
        return checkNotNull(result.openAPI) {
            "Unable to parse OpenAPI document: ${file.absolutePath}"
        }
    }
}

public data class OpenApiFileInput(
    val file: File,
)
