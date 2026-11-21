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
import java.io.File

internal class OpenApiSyncTest : MongoTestFixture() {

    @Test
    @DisplayName("OpenAPI-файл комплексно синхронизируется с MongoDB при добавлении, обновлении и удалении запросов")
    fun openApiSyncLifecycle() = runBlocking {
        // Загружаем начальную OpenAPI-спецификацию и записываем два запроса через frontend
        val frontend = OpenApiFileFrontend(grabber)
        frontend.grab(OpenApiFileInput(openApiFile("initial.yaml")), integrationMeta).getOrThrow()
        val initialApi = storedApi()
        assertEquals(2, initialApi.servers.single().requests.size)
        val initialResponseId = checkNotNull(
            initialApi.storedRequest("/items", serverUrl = "http://openapi.test").responseData.getValue(200).id,
        )

        // Применяем измененную спецификацию с обновленным первым запросом и без второго
        frontend.grab(OpenApiFileInput(openApiFile("updated.yaml")), integrationMeta).getOrThrow()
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

        // Повторяем чтение измененной спецификации и проверяем идемпотентность синхронизации
        val repeatedDiff = frontend.grab(
            OpenApiFileInput(openApiFile("updated.yaml")),
            integrationMeta,
        ).getOrThrow()
        assertTrue(repeatedDiff.changes.isEmpty())
    }
}

/**
 * Resolves an OpenAPI test resource as a file.
 *
 * @param fileName YAML file name in the OpenAPI sync resource directory.
 * @return OpenAPI specification file.
 */
private fun openApiFile(fileName: String): File {
    val resource = checkNotNull(OpenApiSyncTest::class.java.getResource("/openapi/sync/$fileName")) {
        "OpenAPI test resource not found: $fileName"
    }
    return File(resource.toURI())
}
