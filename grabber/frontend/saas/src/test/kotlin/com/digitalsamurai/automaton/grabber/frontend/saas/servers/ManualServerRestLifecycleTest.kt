package com.digitalsamurai.automaton.grabber.frontend.saas.servers

import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.AddHttpRequestRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.requests.UpdateHttpRequestRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.servers.AddServerRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.support.RestMongoTestFixture
import com.digitalsamurai.automaton.saas.contracts.ApiTreeDto
import com.digitalsamurai.automaton.saas.contracts.BodyDto
import com.digitalsamurai.automaton.saas.contracts.ErrorResponseDto
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import com.digitalsamurai.automaton.saas.contracts.JsonSchemaDto
import com.digitalsamurai.automaton.saas.contracts.LifecycleStatusDto
import com.digitalsamurai.automaton.saas.contracts.ResponseDto
import com.digitalsamurai.automaton.saas.contracts.SchemaValueDto
import com.digitalsamurai.automaton.saas.contracts.ServerDto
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class ManualServerRestLifecycleTest : RestMongoTestFixture() {

    /**
     * Проверяет жизненный цикл ручного сервера и его HTTP-запроса через REST.
     *
     * @return Unit после завершения сценария.
     */
    @Test
    @DisplayName("REST: добавление, обновление, деактивация и удаление ручного сервера и HTTP-запроса")
    fun manualServerAndRequestLifecycle() = testApplication {
        application { configureRest() }
        val client = createClient {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        val serverUrl = "https://manual.example.com"

        // Создаем ручной сервер и проверяем конфликт повторного добавления
        val addServerResponse = client.post("/api/v1/servers") {
            contentType(ContentType.Application.Json)
            setBody(AddServerRequestDto(serverUrl))
        }
        assertEquals(HttpStatusCode.Created, addServerResponse.status)
        val server = addServerResponse.body<ServerDto>()
        assertEquals(LifecycleStatusDto.ACTIVE, server.status)

        val duplicateResponse = client.post("/api/v1/servers") {
            contentType(ContentType.Application.Json)
            setBody(AddServerRequestDto(serverUrl))
        }
        assertEquals(HttpStatusCode.Conflict, duplicateResponse.status)
        assertEquals("DuplicateServerException", duplicateResponse.body<ErrorResponseDto>().code)

        // Добавляем HTTP-запрос со схемой ответа
        val addRequestResponse = client.post("/api/v1/requests") {
            contentType(ContentType.Application.Json)
            setBody(
                AddHttpRequestRequestDto(
                    serverUrl = serverUrl,
                    request = HttpRequestDto(
                        path = "/users",
                        type = HttpMethodDto.GET,
                        description = "Initial request",
                        responseData = mapOf(
                            200 to ResponseDto(
                                description = "Successful response",
                                body = BodyDto.Json(
                                    JsonSchemaDto.ObjectValue(
                                        properties = mapOf("name" to SchemaValueDto.StringValue),
                                        required = setOf("name"),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.Created, addRequestResponse.status)
        val request = addRequestResponse.body<HttpRequestDto>()
        assertTrue(request.responseData.getValue(200).id != null)

        // Проверяем запрет удаления сервера с зависимым запросом
        val serverDependencyResponse = client.delete("/api/v1/servers") {
            parameter("url", serverUrl)
        }
        assertEquals(HttpStatusCode.Conflict, serverDependencyResponse.status)

        // Обновляем описание запроса, сохраняя его бизнес-ключ и ответы
        val updateResponse = client.put("/api/v1/requests") {
            parameter("serverUrl", serverUrl)
            parameter("path", request.path)
            parameter("type", request.type.name)
            contentType(ContentType.Application.Json)
            setBody(UpdateHttpRequestRequestDto(request.copy(description = "Updated request")))
        }
        assertEquals(HttpStatusCode.OK, updateResponse.status)
        assertEquals("Updated request", updateResponse.body<HttpRequestDto>().description)

        // Деактивируем и удаляем запрос
        val deactivateRequestResponse = client.post("/api/v1/requests/deactivate") {
            parameter("serverUrl", serverUrl)
            parameter("path", request.path)
            parameter("type", request.type.name)
        }
        assertEquals(HttpStatusCode.OK, deactivateRequestResponse.status)
        assertEquals(LifecycleStatusDto.INACTIVE, deactivateRequestResponse.body<HttpRequestDto>().status)

        val deleteRequestResponse = client.delete("/api/v1/requests") {
            parameter("serverUrl", serverUrl)
            parameter("path", request.path)
            parameter("type", request.type.name)
        }
        assertEquals(HttpStatusCode.OK, deleteRequestResponse.status)

        // Деактивируем и удаляем освобожденный сервер
        val deactivateServerResponse = client.post("/api/v1/servers/deactivate") {
            parameter("url", serverUrl)
        }
        assertEquals(HttpStatusCode.OK, deactivateServerResponse.status)
        assertEquals(LifecycleStatusDto.INACTIVE, deactivateServerResponse.body<ServerDto>().status)

        val deleteServerResponse = client.delete("/api/v1/servers") {
            parameter("url", serverUrl)
        }
        assertEquals(HttpStatusCode.OK, deleteServerResponse.status)
        assertTrue(client.get("/api/v1/tree").body<ApiTreeDto>().servers.isEmpty())
    }
}
