package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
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
    public suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberAddMockException> {
        return storage.addMock(mock = mock, meta = meta)
    }
}
