package com.digitalsamurai.automaton.grabber.sync

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.PathSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.TEST_SERVER_URL
import com.digitalsamurai.automaton.grabber.support.storedRequest
import com.digitalsamurai.automaton.grabber.support.testApi
import com.digitalsamurai.automaton.grabber.support.testApiFromServers
import com.digitalsamurai.automaton.grabber.support.testRequest
import com.digitalsamurai.automaton.grabber.support.testResponse
import com.digitalsamurai.automaton.grabber.support.testServer
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class ApiSyncTest : MongoTestFixture() {

    @Test
    @DisplayName("Синхронизация дерева API выполняет добавление, обновление, идемпотентное чтение и удаление узлов")
    fun apiLifecycle() = runBlocking {
        // Создаем начальное дерево сервера, запроса и ответа
        val originalRequest = testRequest(path = "/items", description = "Initial request")
        val originalApi = testApi(originalRequest, serverName = "Initial server")
        val initialDiff = sync(originalApi)
        assertEquals(3, initialDiff.changes.size)
        assertTrue(initialDiff.changes.all { it.type == AutomatonGrabberNodeChange.Type.ADDED })
        assertEquals("Initial request", storedApi().storedRequest("/items").description)

        // Повторяем синхронизацию и проверяем отсутствие изменений и записей
        val initialVersions = documentVersions()
        assertTrue(sync(originalApi).changes.isEmpty())
        assertEquals(initialVersions, documentVersions())

        // Обновляем сервер, запрос и ответ с проверкой измененных полей
        val updatedResponse = testResponse(
            description = "Updated response",
            headers = listOf(Header(name = "X-Test")),
        )
        val updatedRequest = originalRequest.copy(
            description = "Updated request",
            pathParameters = PathSchema(parameters = mapOf("id" to SchemaValue.StringValue)),
            responseData = mapOf(200 to updatedResponse),
        )
        val updatedApi = testApi(updatedRequest, serverName = "Updated server")
        val updateDiff = sync(updatedApi)
        assertEquals(3, updateDiff.changes.size)
        assertTrue(updateDiff.changes.all { it.type == AutomatonGrabberNodeChange.Type.UPDATED })
        assertEquals(
            setOf("name"),
            updateDiff.changes.single { it.node is AutomatonGrabberNodeKey.Server }.changedFields,
        )
        assertEquals(
            setOf("description", "pathParameters"),
            updateDiff.changes.single { it.node is AutomatonGrabberNodeKey.HttpRequest }.changedFields,
        )
        assertEquals(
            setOf("description", "headers"),
            updateDiff.changes.single { it.node is AutomatonGrabberNodeKey.Response }.changedFields,
        )

        // Добавляем ответ, запрос и сервер с их поддеревьями
        val serverId = document("server", "url", TEST_SERVER_URL).getObjectId("_id").toHexString()
        val requestId = document("http_request", "path", "/items").getObjectId("_id").toHexString()
        val versionsBeforeAddition = documentVersions()
        val expandedRequest = updatedRequest.copy(
            responseData = updatedRequest.responseData + (201 to testResponse(description = "Created response")),
        )
        val secondServer = testServer(
            testRequest(path = "/second"),
            name = "Second server",
            url = "http://second.test",
        )
        val expandedApi = testApiFromServers(
            listOf(
                testServer(
                    expandedRequest,
                    testRequest(path = "/health"),
                    name = "Updated server",
                    url = TEST_SERVER_URL,
                ),
                secondServer,
            ),
        )
        val additionDiff = sync(expandedApi)
        assertEquals(6, additionDiff.changes.size)
        assertTrue(additionDiff.changes.all { it.type == AutomatonGrabberNodeChange.Type.ADDED })
        val versionsAfterAddition = documentVersions()
        assertEquals(versionsBeforeAddition.getValue(serverId) + 1, versionsAfterAddition.getValue(serverId))
        assertEquals(versionsBeforeAddition.getValue(requestId) + 1, versionsAfterAddition.getValue(requestId))
        assertEquals(2, storedApi().servers.size)
        assertEquals(2, storedApi().storedRequest("/items").responseData.size)

        // Удаляем ответ, запрос и сервер без зависимостей
        val reducedApi = testApi(updatedRequest, serverName = "Updated server")
        val removalDiff = sync(reducedApi)
        assertEquals(6, removalDiff.changes.size)
        assertTrue(removalDiff.changes.all { it.type == AutomatonGrabberNodeChange.Type.REMOVED })
        assertEquals(1, storedApi().servers.size)
        assertEquals(1, storedApi().servers.single().requests.size)
        assertEquals(1, storedApi().storedRequest("/items").responseData.size)

        // Изменяем бизнес-ключи и проверяем замену старого поддерева новым
        val rekeyedRequest = updatedRequest.copy(
            path = "/renamed",
            type = HttpRequestType.POST,
            responseData = mapOf(204 to updatedResponse),
        )
        val rekeyDiff = sync(testApi(rekeyedRequest, serverName = "Updated server"))
        assertTrue(rekeyDiff.changes.any { it.type == AutomatonGrabberNodeChange.Type.REMOVED })
        assertTrue(rekeyDiff.changes.any { it.type == AutomatonGrabberNodeChange.Type.ADDED })
        val rekeyedApi = storedApi()
        assertEquals(1, rekeyedApi.servers.single().requests.size)
        assertEquals("Updated request", rekeyedApi.storedRequest("/renamed", type = HttpRequestType.POST).description)
        assertTrue(rekeyedApi.storedRequest("/renamed", type = HttpRequestType.POST).responseData.containsKey(204))

        // Очищаем спецификацию и проверяем удаление всего независимого дерева
        sync(testApiFromServers(emptyList()))
        assertTrue(storedApi().servers.isEmpty())
        assertTrue(documentVersions().isEmpty())
    }

    @Test
    @DisplayName("Синхронизация изменяет только деревья текущего владельца и сохраняет чужие данные")
    fun managedScopeLifecycle() = runBlocking {
        // Создаем дерево интеграции
        val integrationApi = testApi(testRequest(path = "/integration"))
        sync(integrationApi)

        // Создаем ручное дерево и проверяем сохранение дерева интеграции
        val manualMeta = userMeta
        val manualApi = testApi(
            testRequest(path = "/manual"),
            serverName = "Manual server",
            serverUrl = "http://manual.test",
        )
        sync(manualApi, manualMeta)
        assertEquals(2, storedApi().servers.size)

        // Очищаем дерево интеграции и проверяем неизменность ручного дерева
        sync(testApiFromServers(emptyList()))
        val remainingApi = storedApi()
        assertEquals(listOf("http://manual.test"), remainingApi.servers.map { it.url })
        assertEquals("Test request", remainingApi.storedRequest("/manual", serverUrl = "http://manual.test").description)

        // Удаляем ручное дерево его владельцем
        sync(testApiFromServers(emptyList()), manualMeta)
        assertTrue(storedApi().servers.isEmpty())
    }
}
