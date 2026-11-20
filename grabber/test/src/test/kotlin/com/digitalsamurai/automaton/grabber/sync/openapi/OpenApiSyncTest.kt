package com.digitalsamurai.automaton.grabber.sync.openapi

import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileFrontend
import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileInput
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.storedRequest
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

internal class OpenApiSyncTest : MongoTestFixture() {

    @TempDir
    lateinit var tempDir: Path

    @Test
    @DisplayName("OpenAPI-файл комплексно синхронизируется с MongoDB при добавлении, обновлении и удалении запросов")
    fun openApiSyncLifecycle() = runBlocking {
        // Создаем OpenAPI-файл и записываем два запроса через frontend
        val frontend = OpenApiFileFrontend(grabber)
        val inputFile = tempDir.resolve("openapi.yaml").toFile()
        inputFile.writeText(openApiDocument(primaryDescription = "Initial request", includeSecondary = true))
        frontend.grab(OpenApiFileInput(inputFile), integrationMeta).getOrThrow()
        val initialApi = storedApi()
        assertEquals(2, initialApi.servers.single().requests.size)
        val initialResponseId = checkNotNull(
            initialApi.storedRequest("/items", serverUrl = "http://openapi.test").responseData.getValue(200).id,
        )

        // Обновляем первый запрос и удаляем второй через изменение файла
        inputFile.writeText(openApiDocument(primaryDescription = "Updated request", includeSecondary = false))
        frontend.grab(OpenApiFileInput(inputFile), integrationMeta).getOrThrow()
        val updatedApi = storedApi()
        assertEquals(1, updatedApi.servers.single().requests.size)
        assertEquals(
            "Updated request",
            updatedApi.storedRequest("/items", serverUrl = "http://openapi.test").description,
        )
        assertEquals(
            initialResponseId,
            updatedApi.storedRequest("/items", serverUrl = "http://openapi.test").responseData.getValue(200).id,
        )

        // Повторяем чтение файла и проверяем идемпотентность синхронизации
        val repeatedDiff = frontend.grab(OpenApiFileInput(inputFile), integrationMeta).getOrThrow()
        assertTrue(repeatedDiff.changes.isEmpty())
    }
}

/**
 * Creates an OpenAPI document for the integration lifecycle test.
 *
 * @param primaryDescription summary of the primary request.
 * @param includeSecondary whether the secondary request is present.
 * @return YAML OpenAPI document.
 */
private fun openApiDocument(primaryDescription: String, includeSecondary: Boolean): String {
    val secondaryPath = if (includeSecondary) {
        """
  /health:
    get:
      summary: Health request
      responses:
        '204':
          description: No content
        """.trimIndent().prependIndent("  ")
    } else {
        ""
    }
    return """
openapi: 3.0.3
info:
  title: OpenAPI integration test
  version: 1.0.0
servers:
  - url: http://openapi.test
paths:
  /items:
    get:
      summary: $primaryDescription
      responses:
        '200':
          description: Successful response
          content:
            application/json:
              schema:
                type: object
                required:
                  - message
                properties:
                  message:
                    type: string
$secondaryPath
    """.trimIndent()
}
