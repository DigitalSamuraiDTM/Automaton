package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberAddMockResult
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberSyncApiResult

public class AutomatonGrabber<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Synchronizes the parsed API and prints the persisted synchronization result.
     *
     * @param request desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a conflict without persisted changes.
     */
    public suspend fun sync(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberSyncApiResult {
        val result = storage.syncApi(request = request, meta = meta)
        return result
    }

    /**
     * Reads the API tree with stable identifiers assigned to persisted responses.
     *
     * @param meta metadata required by the storage.
     * @return stored API representation.
     */
    public suspend fun getApi(meta: M): AutomatonGrabberParsedApi {
        return storage.getApi(meta)
    }

    /**
     * Adds a mock linked to a concrete API response.
     *
     * @param mock mock with a custom or generated identifier.
     * @param meta metadata required by the storage.
     * @return added mock or a conflict without persisted changes.
     */
    public suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberAddMockResult {
        return storage.addMock(mock = mock, meta = meta)
    }
}
