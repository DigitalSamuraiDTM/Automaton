package com.digitalsamurai.automaton.grabber.requests

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.exceptionOrNull
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.grabber.representation.request.UpdateHttpRequest
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.TEST_SERVER_URL
import com.digitalsamurai.automaton.grabber.support.storedRequest
import com.digitalsamurai.automaton.grabber.support.testApi
import com.digitalsamurai.automaton.grabber.support.testMockResponse
import com.digitalsamurai.automaton.grabber.support.testRequest
import com.digitalsamurai.automaton.grabber.support.testResponse
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.bson.Document
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class HttpRequestLifecycleTest : MongoTestFixture() {

    @Test
    @DisplayName("HTTP-запрос создается, обновляет моки, деактивируется при зависимостях и удаляется без них")
    fun requestLifecycle() = runBlocking {
        // Создаем зависимый и независимый запросы в одном дереве API
        val dependentRequest = testRequest(
            path = "/dependent",
            description = "Initial dependent request",
            status = HttpRequestLifecycleStatus.INACTIVE,
        )
        val independentRequest = testRequest(path = "/independent")
        sync(testApi(dependentRequest, independentRequest))
        var storedApi = storedApi()
        assertEquals(
            HttpRequestLifecycleStatus.ACTIVE,
            storedApi.storedRequest("/dependent").status,
        )
        assertEquals(
            HttpRequestLifecycleStatus.ACTIVE,
            storedApi.storedRequest("/independent").status,
        )

        // Создаем мок и привязываем его к ответу зависимого запроса
        val responseId = checkNotNull(storedApi.storedRequest("/dependent").responseData.getValue(200).id)
        grabber.mocks.addMock(
            AddMock(
                id = "dependent200",
                name = "Dependent response",
                description = "Request lifecycle mock",
                responseData = testMockResponse(),
                responseId = responseId,
            ),
            userMeta,
        ).getOrThrow()

        // Обновляем запрос и проверяем необходимость повторной валидации мока
        sync(testApi(dependentRequest.copy(description = "Changed dependent request"), independentRequest))
        val mockStatusAfterUpdate = document("mock", "mockId", "dependent200")
            .get("status", Document::class.java)
        assertEquals("REQUIRES_VALIDATION", mockStatusAfterUpdate.getString("validation"))
        assertEquals(AutomatonGrabberMockLifecycleStatus.ACTIVE.name, mockStatusAfterUpdate.getString("lifecycle"))

        // Удаляем зависимый запрос из спецификации и проверяем его деактивацию
        sync(testApi(independentRequest))
        storedApi = storedApi()
        assertEquals(HttpRequestLifecycleStatus.INACTIVE, storedApi.storedRequest("/dependent").status)
        assertEquals(responseId, storedApi.storedRequest("/dependent").responseData.getValue(200).id)
        assertEquals("INACTIVE", document("http_request", "path", "/dependent").getString("status"))

        // Повторяем синхронизацию и проверяем отсутствие записей
        val versionsBeforeRepeatedSync = documentVersions()
        sync(testApi(independentRequest))
        assertEquals(versionsBeforeRepeatedSync, documentVersions())

        // Удаляем оба запроса и проверяем очистку только независимого поддерева
        sync(testApi())
        storedApi = storedApi()
        assertEquals(1, storedApi.servers.size)
        assertEquals(1, storedApi.servers.single().requests.size)
        assertEquals(HttpRequestLifecycleStatus.INACTIVE, storedApi.storedRequest("/dependent").status)
        assertEquals(1, documents("http_response").size)
        assertTrue(
            collection.find(
                com.mongodb.client.model.Filters.and(
                    com.mongodb.client.model.Filters.eq("metadata.teamId", teamId),
                    com.mongodb.client.model.Filters.eq("path", "/independent"),
                ),
            ).toList().isEmpty(),
        )
    }

    @Test
    @DisplayName("Ручной HTTP-запрос добавляется, обновляется, деактивируется и удаляется с учетом зависимых моков")
    fun manualRequestLifecycle() = runBlocking {
        // Создаем вручную управляемый сервер и два HTTP-запроса
        sync(testApi(), userMeta)
        val initialRequest = testRequest(
            path = "/manual",
            responses = mapOf(
                200 to testResponse(),
                201 to testResponse(description = "Created response"),
            ),
        )
        val addedRequest = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = initialRequest),
            userMeta,
        ).getOrThrow()
        grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = testRequest(path = "/removable")),
            userMeta,
        ).getOrThrow()
        assertEquals(HttpRequestLifecycleStatus.ACTIVE, addedRequest.status)
        assertEquals(setOf(200, 201), addedRequest.responseData.keys)
        val responseId = checkNotNull(addedRequest.responseData.getValue(200).id)
        assertEquals(2, documents("http_request").size)

        // Создаем зависимый мок
        grabber.mocks.addMock(
            AddMock(
                id = "manualRequest200",
                name = "Manual request response",
                description = null,
                responseData = testMockResponse(),
                responseId = responseId,
            ),
            userMeta,
        ).getOrThrow()

        // Проверяем запрет удаления ответа с зависимым моком через обновление
        val versionsBeforeRejectedUpdate = documentVersions()
        val rejectedUpdate = grabber.request.updateHttpRequest(
            UpdateHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = addedRequest.path,
                type = addedRequest.type,
                request = addedRequest.copy(responseData = emptyMap()),
            ),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberUpdateHttpRequestException.ResponseHasMocks::class.java,
            rejectedUpdate.exceptionOrNull(),
        )
        assertEquals(versionsBeforeRejectedUpdate, documentVersions())

        // Обновляем запрос и его ответы, сохраняя бизнес-ключ и жизненный статус
        val updatedRequest = grabber.request.updateHttpRequest(
            UpdateHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = addedRequest.path,
                type = addedRequest.type,
                request = addedRequest.copy(
                    path = "/ignored",
                    type = HttpRequestType.POST,
                    description = "Updated manual request",
                    requestData = RequestData(headers = listOf(Header(name = "X-Test"))),
                    responseData = mapOf(
                        200 to testResponse(description = "Updated response"),
                        202 to testResponse(description = "Accepted response"),
                    ),
                    status = HttpRequestLifecycleStatus.INACTIVE,
                ),
            ),
            userMeta,
        ).getOrThrow()
        assertEquals("/manual", updatedRequest.path)
        assertEquals(HttpRequestType.GET, updatedRequest.type)
        assertEquals(HttpRequestLifecycleStatus.ACTIVE, updatedRequest.status)
        assertEquals("Updated manual request", updatedRequest.description)
        assertEquals(listOf(Header(name = "X-Test")), updatedRequest.requestData.headers)
        assertEquals(setOf(200, 202), updatedRequest.responseData.keys)
        assertEquals(responseId, updatedRequest.responseData.getValue(200).id)
        checkNotNull(updatedRequest.responseData.getValue(202).id)
        val mockStatusAfterUpdate = document("mock", "mockId", "manualRequest200")
            .get("status", Document::class.java)
        assertEquals("REQUIRES_VALIDATION", mockStatusAfterUpdate.getString("validation"))
        assertEquals("ACTIVE", mockStatusAfterUpdate.getString("lifecycle"))

        // Проверяем запрет удаления запроса с зависимостью и его деактивацию
        val rejectedDeletion = grabber.request.deleteHttpRequest(
            DeleteHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = updatedRequest.path,
                type = updatedRequest.type,
            ),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberDeleteHttpRequestException.HasMocks::class.java,
            rejectedDeletion.exceptionOrNull(),
        )
        val deactivatedRequest = grabber.request.deactivateHttpRequest(
            DeactivateHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = updatedRequest.path,
                type = updatedRequest.type,
            ),
            userMeta,
        ).getOrThrow()
        assertEquals(HttpRequestLifecycleStatus.INACTIVE, deactivatedRequest.status)
        assertEquals(responseId, deactivatedRequest.responseData.getValue(200).id)
        val mockStatusAfterDeactivation = document("mock", "mockId", "manualRequest200")
            .get("status", Document::class.java)
        assertEquals("INACTIVE", mockStatusAfterDeactivation.getString("lifecycle"))
        assertEquals("REQUIRES_VALIDATION", mockStatusAfterDeactivation.getString("validation"))

        // Удаляем зависимость, затем оба запроса и проверяем очистку их поддеревьев
        val mockMetadata = document("mock", "mockId", "manualRequest200")
            .get("metadata", Document::class.java)
        grabber.mocks.deleteMock(
            DeleteMock(
                mockId = "manualRequest200",
                responseId = responseId,
                version = mockMetadata.get("version", Number::class.java).toLong(),
            ),
            userMeta,
        ).getOrThrow()
        grabber.request.deleteHttpRequest(
            DeleteHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = deactivatedRequest.path,
                type = deactivatedRequest.type,
            ),
            userMeta,
        ).getOrThrow()
        grabber.request.deleteHttpRequest(
            DeleteHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = "/removable",
                type = HttpRequestType.GET,
            ),
            userMeta,
        ).getOrThrow()
        assertTrue(documents("http_request").isEmpty())
        assertTrue(documents("http_response").isEmpty())
        assertTrue(documents("mock").isEmpty())
        assertTrue(storedApi().servers.single().requests.isEmpty())
    }

    @Test
    @DisplayName("Ручные операции соблюдают уникальность запроса и доступ только команды-владельца сервера")
    fun manualRequestAccessAndUniqueness() = runBlocking {
        // Создаем запросы с одинаковым path, но разными HTTP-методами
        sync(testApi(), userMeta)
        val initialRequest = testRequest(path = "/protected")
        val addedRequest = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = initialRequest),
            userMeta,
        ).getOrThrow()
        grabber.request.addHttpRequest(
            AddHttpRequest(
                serverUrl = TEST_SERVER_URL,
                request = testRequest(path = "/protected", type = HttpRequestType.POST),
            ),
            userMeta,
        ).getOrThrow()
        assertEquals(2, documents("http_request").size)

        // Проверяем уникальность полного бизнес-ключа и откат дубликата
        val versionsBeforeDuplicate = documentVersions()
        val duplicate = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = initialRequest),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberAddHttpRequestException.DuplicateRequest::class.java,
            duplicate.exceptionOrNull(),
        )
        assertEquals(versionsBeforeDuplicate, documentVersions())

        // Проверяем запрет всех ручных операций для другой команды
        val foreignMeta = SaaSMongoStorageMeta(
            teamId = "${teamId}_foreign",
            actor = SaaSActorMeta.User(id = "foreign-user"),
        )
        val foreignResults = listOf(
            grabber.request.addHttpRequest(
                AddHttpRequest(serverUrl = TEST_SERVER_URL, request = testRequest(path = "/foreign")),
                foreignMeta,
            ),
            grabber.request.updateHttpRequest(
                UpdateHttpRequest(
                    serverUrl = TEST_SERVER_URL,
                    path = addedRequest.path,
                    type = addedRequest.type,
                    request = addedRequest.copy(description = "Foreign update"),
                ),
                foreignMeta,
            ),
            grabber.request.deactivateHttpRequest(
                DeactivateHttpRequest(
                    serverUrl = TEST_SERVER_URL,
                    path = addedRequest.path,
                    type = addedRequest.type,
                ),
                foreignMeta,
            ),
            grabber.request.deleteHttpRequest(
                DeleteHttpRequest(
                    serverUrl = TEST_SERVER_URL,
                    path = addedRequest.path,
                    type = addedRequest.type,
                ),
                foreignMeta,
            ),
        )
        foreignResults.forEach { result ->
            assertInstanceOf(AutomatonGrabberException.TeamAccessDenied::class.java, result.exceptionOrNull())
        }
        assertEquals(versionsBeforeDuplicate, documentVersions())

        // Проверяем запрет ручного управления интеграцией и API-управляемым сервером
        val integrationActorMeta = SaaSMongoStorageMeta(
            teamId = teamId,
            actor = SaaSActorMeta.Integration(id = "manual-operation-integration"),
        )
        val integrationActorResult = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = testRequest(path = "/integration")),
            integrationActorMeta,
        )
        assertInstanceOf(
            AutomatonGrabberException.UserActorRequired::class.java,
            integrationActorResult.exceptionOrNull(),
        )
        val integrationServerUrl = "http://integration.grabber.test"
        sync(testApi(serverUrl = integrationServerUrl), integrationMeta)
        val managedServerResult = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = integrationServerUrl, request = testRequest(path = "/managed")),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberException.ServerManagedByIntegration::class.java,
            managedServerResult.exceptionOrNull(),
        )
        assertEquals(2, documents("http_request").size)
    }
}
