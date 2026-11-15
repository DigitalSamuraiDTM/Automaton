package com.digitalsamurai.automaton.grabber.frontend.openapi.file

import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberSyncApiResult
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
     * @return OpenAPI model parsed by Swagger Parser.
     */
    public suspend fun grab(
        input: OpenApiFileInput,
        meta: M,
    ): AutomatonGrabberSyncApiResult {
        val openApi = parse(input.file)
        val request = parsedApiMapper.getParsedApi(openApi)
        val syncResult = grabber.sync(request = request, meta = meta)
        return syncResult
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
