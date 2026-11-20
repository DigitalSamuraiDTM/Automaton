package com.digitalsamurai.automaton.grabber.requests

import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.storedRequest
import com.digitalsamurai.automaton.grabber.support.testApi
import com.digitalsamurai.automaton.grabber.support.testMockResponse
import com.digitalsamurai.automaton.grabber.support.testRequest
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.bson.Document
import org.junit.jupiter.api.Assertions.assertEquals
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
        grabber.mockInteractor.addMock(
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
}
