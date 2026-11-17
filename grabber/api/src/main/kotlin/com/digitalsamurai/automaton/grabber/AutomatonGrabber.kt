package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabber<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Synchronizes the parsed API.
     *
     * @param request desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a typed synchronization error.
     */
    @Throws(
        AutomatonGrabberSyncException.Conflict::class,
        AutomatonGrabberSyncException.Storage::class,
    )
    public suspend fun sync(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, AutomatonGrabberSyncException> {
        return storage.syncApi(request = request, meta = meta)
    }

    /**
     * Reads the API tree with stable identifiers assigned to persisted responses.
     *
     * @param meta metadata required by the storage.
     * @return stored API representation or a typed read error.
     */
    @Throws(AutomatonGrabberGetApiException.Storage::class)
    public suspend fun getApi(
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi, AutomatonGrabberGetApiException> {
        return storage.getApi(meta)
    }

    /**
     * Adds a mock linked to a concrete API response.
     *
     * @param mock mock with a custom or generated identifier.
     * @param meta metadata required by the storage.
     * @return added mock or a typed addition error.
     */
    @Throws(
        AutomatonGrabberAddMockException.ResponseNotFound::class,
        AutomatonGrabberAddMockException.InvalidResponse::class,
        AutomatonGrabberAddMockException.DuplicateId::class,
        AutomatonGrabberAddMockException.ResponseConcurrentModification::class,
        AutomatonGrabberAddMockException.Storage::class,
    )
    public suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberAddMockException> {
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
        AutomatonGrabberUpdateMockException.MockNotFound::class,
        AutomatonGrabberUpdateMockException.ResponseNotFound::class,
        AutomatonGrabberUpdateMockException.InvalidResponse::class,
        AutomatonGrabberUpdateMockException.MockConcurrentModification::class,
        AutomatonGrabberUpdateMockException.ResponseConcurrentModification::class,
        AutomatonGrabberUpdateMockException.Storage::class,
    )
    public suspend fun updateMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberUpdateMockException> {
        return storage.updateMock(mock = mock, meta = meta)
    }
}
