package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabberMockInteractor<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Adds a mock linked to a concrete API response.
     *
     * @param mock mock with a custom or generated identifier.
     * @param meta metadata required by the storage.
     * @return added mock or a typed addition error.
     */
    @Throws(
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.InvalidResponse::class,
        AutomatonGrabberAddMockException.DuplicateId::class,
        AutomatonGrabberException.ResponseConcurrentModification::class,
        AutomatonGrabberAddMockException.Storage::class,
    )
    public suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return storage.addMock(mock = mock, meta = meta)
    }

    // TODO Разделить модели добавления и обновления, чтобы идентификаторы не имели контекстно зависимый смысл.
    /**
     * Updates an existing mock without changing its identifier or parent response.
     * For this operation, [AutomatonGrabberMock.id] identifies the mock and
     * [AutomatonGrabberMock.responseId] identifies its existing parent response.
     *
     * @param mock existing mock identifiers and the new name, description and response data.
     * @param meta metadata required by the storage.
     * @return updated mock or a typed validation, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.InvalidResponse::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberException.ResponseConcurrentModification::class,
        AutomatonGrabberUpdateMockException.Storage::class,
    )
    public suspend fun updateMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return storage.updateMock(mock = mock, meta = meta)
    }

    /**
     * Deactivates an existing mock by applying the domain deactivation policy.
     * The stored content is used as the policy input; the supplied model identifies the mock and its parent response.
     *
     * @param mock existing mock and parent response identifiers.
     * @param meta metadata required by the storage.
     * @return deactivated mock or a typed lookup, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberDeactivateMockException.Storage::class,
    )
    public suspend fun deactivateMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return storage.deactivateMock(mock = mock, meta = meta)
    }
}
