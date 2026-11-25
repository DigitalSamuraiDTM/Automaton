package com.digitalsamurai.automaton.grabber.frontend.saas.sync.openapi

import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.AddMockRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.UpdateMockRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.support.RestMongoTestFixture
import com.digitalsamurai.automaton.saas.contracts.ApiDiffDto
import com.digitalsamurai.automaton.saas.contracts.ApiTreeDto
import com.digitalsamurai.automaton.saas.contracts.LifecycleStatusDto
import com.digitalsamurai.automaton.saas.contracts.MockDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseBodyDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseDataDto
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class OpenApiRestLifecycleTest : RestMongoTestFixture() {

    /**
     * Проверяет загрузку OpenAPI, чтение дерева и жизненный цикл связанного мока через REST.
     *
     * @return Unit после завершения сценария.
     */
    @Test
    @DisplayName("REST: загрузка OpenAPI, чтение дерева и добавление, обновление, деактивация и удаление мока")
    fun openApiAndMockLifecycle() = testApplication {
        application { configureRest() }
        val client = createClient {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

        // Загружаем OpenAPI и проверяем diff синхронизации
        val syncResponse = client.post("/api/v1/openapi/sync") {
            contentType(ContentType.Text.Plain)
            setBody(loadOpenApi())
        }
        assertEquals(HttpStatusCode.OK, syncResponse.status)
        val diff = syncResponse.body<ApiDiffDto>()
        assertTrue(diff.changes.isNotEmpty())

        // Читаем дерево и получаем сохраненный идентификатор ответа
        val tree = client.get("/api/v1/tree").body<ApiTreeDto>()
        val responseId = tree.servers.single()
            .requests.single()
            .responseData.getValue(200)
            .id
        assertNotNull(responseId)

        // Создаем мок через REST и проверяем его читабельное представление
        val responseBody = MockResponseBodyDto.Json(
            buildJsonObject {
                put("id", 1)
                put("name", "Automaton")
            },
        )
        val addResponse = client.post("/api/v1/mocks") {
            contentType(ContentType.Application.Json)
            setBody(
                AddMockRequestDto(
                    id = "authorization200",
                    name = "Successful user response",
                    description = "REST prototype mock",
                    responseId = requireNotNull(responseId),
                    responseData = MockResponseDataDto(
                        headers = mapOf("X-Request-Id" to "rest-test"),
                        body = responseBody,
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, addResponse.status)
        val created = addResponse.body<MockDto>()
        assertEquals("authorization200", created.id)
        assertEquals(LifecycleStatusDto.ACTIVE, created.status.lifecycle)

        // Обновляем мок с версией, полученной из ответа создания
        val updateResponse = client.put("/api/v1/mocks") {
            parameter("id", created.id)
            contentType(ContentType.Application.Json)
            setBody(
                UpdateMockRequestDto(
                    responseId = created.responseId,
                    version = created.version,
                    name = "Updated user response",
                    description = created.description,
                    responseData = created.responseData,
                ),
            )
        }
        assertEquals(HttpStatusCode.OK, updateResponse.status)
        val updated = updateResponse.body<MockDto>()
        assertEquals("Updated user response", updated.name)
        assertTrue(updated.version > created.version)

        // Деактивируем и удаляем мок с контролем актуальной версии
        val deactivateResponse = client.post("/api/v1/mocks/deactivate") {
            parameter("id", updated.id)
            parameter("responseId", updated.responseId)
            parameter("version", updated.version)
        }
        assertEquals(HttpStatusCode.OK, deactivateResponse.status)
        val deactivated = deactivateResponse.body<MockDto>()
        assertEquals(LifecycleStatusDto.INACTIVE, deactivated.status.lifecycle)

        val deleteResponse = client.delete("/api/v1/mocks") {
            parameter("id", deactivated.id)
            parameter("responseId", deactivated.responseId)
            parameter("version", deactivated.version)
        }
        assertEquals(HttpStatusCode.OK, deleteResponse.status)
        assertEquals(deactivated.id, deleteResponse.body<MockDto>().id)
    }

    /**
     * Loads the YAML specification from test resources.
     *
     * @return OpenAPI YAML document.
     */
    private fun loadOpenApi(): String {
        return checkNotNull(javaClass.getResource("/openapi/rest/initial.yaml")).readText()
    }
}
