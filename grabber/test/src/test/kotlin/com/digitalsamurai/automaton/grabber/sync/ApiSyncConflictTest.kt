package com.digitalsamurai.automaton.grabber.sync

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.exceptionOrNull
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.testApi
import com.digitalsamurai.automaton.grabber.support.testRequest
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class ApiSyncConflictTest : MongoTestFixture() {

    @Test
    @DisplayName("Конфликт уникального бизнес-ключа откатывает всю транзакцию синхронизации")
    fun businessKeyConflict() = runBlocking {
        // Создаем исходное дерево и фиксируем его состояние
        sync(testApi(testRequest(path = "/original"), serverName = "Original server"))
        val versionsBeforeConflict = documentVersions()

        // Запускаем синхронизацию другой интеграции с тем же бизнес-ключом сервера
        val anotherIntegration = integrationMeta.copy(
            actor = SaaSActorMeta.Integration(id = "another-integration"),
            sourceRevision = "another-revision",
        )
        val conflict = grabber.sync(
            SyncApi(testApi(testRequest(path = "/conflicting"), serverName = "Conflicting server")),
            anotherIntegration,
        )

        // Проверяем типизированный конфликт и отсутствие частичной записи
        assertInstanceOf(AutomatonGrabberSyncException.Conflict::class.java, conflict.exceptionOrNull())
        assertEquals(versionsBeforeConflict, documentVersions())
        assertEquals(1, documents("server").size)
        assertEquals(1, documents("http_request").size)
        assertEquals(1, documents("http_response").size)
    }
}
