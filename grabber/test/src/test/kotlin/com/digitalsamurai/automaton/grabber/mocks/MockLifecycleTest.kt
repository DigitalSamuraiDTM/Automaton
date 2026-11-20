package com.digitalsamurai.automaton.grabber.mocks

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exceptionOrNull
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock
import com.digitalsamurai.automaton.grabber.representation.request.UpdateMock
import com.digitalsamurai.automaton.grabber.support.MongoTestFixture
import com.digitalsamurai.automaton.grabber.support.storedRequest
import com.digitalsamurai.automaton.grabber.support.testApi
import com.digitalsamurai.automaton.grabber.support.testMockResponse
import com.digitalsamurai.automaton.grabber.support.testRequest
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

internal class MockLifecycleTest : MongoTestFixture() {

    @Test
    @DisplayName("Мок создается, обновляется и деактивируется с валидацией схемы и контролем версий")
    fun mockLifecycle() = runBlocking {
        // Создаем запрос и ответ, к которым будет привязан мок
        sync(testApi(testRequest(path = "/mocked")))
        val responseId = checkNotNull(storedApi().storedRequest("/mocked").responseData.getValue(200).id)
        val invalidResponse = testMockResponse().copy(
            body = MockResponseBody.Json(MockJsonValue.IntegerValue(1)),
        )

        // Проверяем отклонение мока, не соответствующего схеме ответа
        val invalidAddition = grabber.mockInteractor.addMock(
            AddMock(
                id = "invalidMock",
                name = "Invalid mock",
                description = null,
                responseData = invalidResponse,
                responseId = responseId,
            ),
            userMeta,
        )
        assertInstanceOf(AutomatonGrabberException.InvalidResponse::class.java, invalidAddition.exceptionOrNull())
        assertTrue(documents("mock").isEmpty())

        // Создаем валидный мок и записываем его в БД
        val addedMock = grabber.mockInteractor.addMock(
            AddMock(
                id = "authorization200",
                name = "Authorization success",
                description = "Initial mock",
                responseData = testMockResponse(),
                responseId = responseId,
            ),
            userMeta,
        ).getOrThrow()
        assertEquals(AutomatonGrabberMockLifecycleStatus.ACTIVE, addedMock.status.lifecycle)
        assertEquals(AutomatonGrabberMockValidationStatus.VALID, addedMock.status.validation)
        assertEquals(1L, addedMock.version)
        assertEquals(1, documents("mock").size)

        // Проверяем уникальность идентификатора и откат транзакции при дубликате
        val versionsBeforeDuplicate = documentVersions()
        val duplicate = grabber.mockInteractor.addMock(
            AddMock(
                id = addedMock.id,
                name = "Duplicate",
                description = null,
                responseData = testMockResponse(),
                responseId = responseId,
            ),
            userMeta,
        )
        assertInstanceOf(AutomatonGrabberAddMockException.DuplicateId::class.java, duplicate.exceptionOrNull())
        assertEquals(versionsBeforeDuplicate, documentVersions())

        // Обновляем название и содержимое мока с проверкой версий
        val updatedMock = grabber.mockInteractor.updateMock(
            UpdateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = addedMock.version,
                name = "Updated authorization success",
                description = "Updated mock",
                responseData = testMockResponse(message = "updated"),
            ),
            userMeta,
        ).getOrThrow()
        assertEquals("Updated authorization success", updatedMock.name)
        assertEquals(AutomatonGrabberMockValidationStatus.VALID, updatedMock.status.validation)
        assertEquals(addedMock.version + 1, updatedMock.version)

        // Проверяем отклонение невалидного обновления и устаревшей версии
        val invalidUpdate = grabber.mockInteractor.updateMock(
            UpdateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = updatedMock.version,
                name = updatedMock.name,
                description = updatedMock.description,
                responseData = invalidResponse,
            ),
            userMeta,
        )
        assertInstanceOf(AutomatonGrabberException.InvalidResponse::class.java, invalidUpdate.exceptionOrNull())
        val staleUpdate = grabber.mockInteractor.updateMock(
            UpdateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = addedMock.version,
                name = "Stale update",
                description = null,
                responseData = testMockResponse(),
            ),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberException.MockConcurrentModification::class.java,
            staleUpdate.exceptionOrNull(),
        )

        // Деактивируем мок и проверяем сохранение результата
        val deactivatedMock = grabber.mockInteractor.deactivateMock(
            DeactivateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = updatedMock.version,
            ),
            userMeta,
        ).getOrThrow()
        assertEquals(AutomatonGrabberMockLifecycleStatus.INACTIVE, deactivatedMock.status.lifecycle)
        assertEquals(updatedMock.version + 1, deactivatedMock.version)
        val persistedStatus = document("mock", "mockId", addedMock.id)
            .get("status", org.bson.Document::class.java)
        assertEquals("INACTIVE", persistedStatus.getString("lifecycle"))

        // Проверяем конфликт повторной деактивации по устаревшей версии
        val staleDeactivation = grabber.mockInteractor.deactivateMock(
            DeactivateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = updatedMock.version,
            ),
            userMeta,
        )
        assertInstanceOf(
            AutomatonGrabberException.MockConcurrentModification::class.java,
            staleDeactivation.exceptionOrNull(),
        )

        // Обновляем неактивный мок и проверяем сохранение его жизненного статуса
        val updatedInactiveMock = grabber.mockInteractor.updateMock(
            UpdateMock(
                mockId = addedMock.id,
                responseId = responseId,
                version = deactivatedMock.version,
                name = "Inactive mock",
                description = deactivatedMock.description,
                responseData = deactivatedMock.responseData,
            ),
            userMeta,
        ).getOrThrow()
        assertEquals(AutomatonGrabberMockLifecycleStatus.INACTIVE, updatedInactiveMock.status.lifecycle)
        assertEquals(AutomatonGrabberMockValidationStatus.VALID, updatedInactiveMock.status.validation)
    }
}
