package com.digitalsamurai.automaton.grabber.servers

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exceptionOrNull
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ServerLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.AddServer
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateServer
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.grabber.representation.request.DeleteServer
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.TEST_SERVER_URL
import com.digitalsamurai.automaton.grabber.support.testMockResponse
import com.digitalsamurai.automaton.grabber.support.testRequest
import kotlinx.coroutines.runBlocking
import org.bson.Document
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class ServerLifecycleTest : MongoTestFixture() {

    @Test
    @DisplayName("Сервер добавляется, каскадно деактивируется и удаляется только после удаления запросов")
    fun serverLifecycle() = runBlocking {
        // Добавляем основной и пустой серверы и проверяем начальные статусы
        val addedServer = grabber.servers.addServer(AddServer(url = TEST_SERVER_URL), userMeta).getOrThrow()
        val emptyServerUrl = "http://empty.grabber.test"
        grabber.servers.addServer(AddServer(url = emptyServerUrl), userMeta).getOrThrow()
        assertEquals(ServerLifecycleStatus.ACTIVE, addedServer.status)
        assertEquals(TEST_SERVER_URL, addedServer.name)
        assertTrue(addedServer.requests.isEmpty())
        assertEquals(2, documents("server").size)

        // Проверяем уникальность URL и запрет добавления сервера интеграцией
        val duplicate = grabber.servers.addServer(AddServer(url = TEST_SERVER_URL), userMeta)
        assertInstanceOf(
            AutomatonGrabberAddServerException.DuplicateServer::class.java,
            duplicate.exceptionOrNull(),
        )
        val integrationAddition = grabber.servers.addServer(
            AddServer(url = "http://integration-only.grabber.test"),
            integrationMeta,
        )
        assertInstanceOf(
            AutomatonGrabberException.UserActorRequired::class.java,
            integrationAddition.exceptionOrNull(),
        )

        // Добавляем запрос и зависимый мок
        val addedRequest = grabber.request.addHttpRequest(
            AddHttpRequest(serverUrl = TEST_SERVER_URL, request = testRequest(path = "/server-child")),
            userMeta,
        ).getOrThrow()
        val responseId = checkNotNull(addedRequest.responseData.getValue(200).id)
        grabber.mocks.addMock(
            AddMock(
                id = "serverChild200",
                name = "Server child response",
                description = null,
                responseData = testMockResponse(),
                responseId = responseId,
            ),
            userMeta,
        ).getOrThrow()

        // Проверяем запрет удаления сервера с запросами и доступ чужой команды
        val versionsBeforeRejectedDeletion = documentVersions()
        val rejectedDeletion = grabber.servers.deleteServer(DeleteServer(url = TEST_SERVER_URL), userMeta)
        assertInstanceOf(
            AutomatonGrabberDeleteServerException.HasRequests::class.java,
            rejectedDeletion.exceptionOrNull(),
        )
        assertEquals(versionsBeforeRejectedDeletion, documentVersions())
        val foreignDeactivation = grabber.servers.deactivateServer(
            DeactivateServer(url = TEST_SERVER_URL),
            userMeta.copy(teamId = "${teamId}_foreign"),
        )
        assertInstanceOf(
            AutomatonGrabberException.TeamAccessDenied::class.java,
            foreignDeactivation.exceptionOrNull(),
        )

        // Деактивируем сервер и проверяем каскад на запросы и моки
        val deactivatedServer = grabber.servers.deactivateServer(
            DeactivateServer(url = TEST_SERVER_URL),
            userMeta,
        ).getOrThrow()
        assertEquals(ServerLifecycleStatus.INACTIVE, deactivatedServer.status)

        val deactivatedRequest = deactivatedServer.requests.filterIsInstance<ParsedApiRequest.Http>().single()
        assertEquals(HttpRequestLifecycleStatus.INACTIVE, deactivatedRequest.status)
        assertEquals(responseId, deactivatedRequest.responseData.getValue(200).id)
        val requestDocument = document("http_request", "path", "/server-child")
        assertEquals("INACTIVE", requestDocument.getString("status"))
        val mockStatus = document("mock", "mockId", "serverChild200")
            .get("status", Document::class.java)
        assertEquals("INACTIVE", mockStatus.getString("lifecycle"))
        assertEquals(1, documents("http_response").size)

        // Повторяем деактивацию и проверяем отсутствие новых записей
        val versionsBeforeRepeatedDeactivation = documentVersions()
        grabber.servers.deactivateServer(DeactivateServer(url = TEST_SERVER_URL), userMeta).getOrThrow()
        assertEquals(versionsBeforeRepeatedDeactivation, documentVersions())

        // Последовательно удаляем зависимости и оба сервера
        val mockMetadata = document("mock", "mockId", "serverChild200")
            .get("metadata", Document::class.java)
        grabber.mocks.deleteMock(
            DeleteMock(
                mockId = "serverChild200",
                responseId = responseId,
                version = mockMetadata.get("version", Number::class.java).toLong(),
            ),
            userMeta,
        ).getOrThrow()
        grabber.request.deleteHttpRequest(
            DeleteHttpRequest(
                serverUrl = TEST_SERVER_URL,
                path = "/server-child",
                type = HttpRequestType.GET,
            ),
            userMeta,
        ).getOrThrow()
        val deletedServer = grabber.servers.deleteServer(DeleteServer(url = TEST_SERVER_URL), userMeta).getOrThrow()
        assertEquals(ServerLifecycleStatus.INACTIVE, deletedServer.status)
        grabber.servers.deleteServer(DeleteServer(url = emptyServerUrl), userMeta).getOrThrow()
        assertTrue(documents("server").isEmpty())
        assertTrue(documents("http_request").isEmpty())
        assertTrue(documents("http_response").isEmpty())
        assertTrue(documents("mock").isEmpty())
    }
}
