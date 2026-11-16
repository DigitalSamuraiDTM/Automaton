package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff

public interface AutomatonGrabberStorageMeta

public interface AutomatonGrabberStorage<M : AutomatonGrabberStorageMeta> {

    /**
     * Reads all server trees available in the storage scope.
     *
     * @param meta metadata defining the storage scope.
     * @return reconstructed API or a typed read error.
     */
    public suspend fun getApi(
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi, AutomatonGrabberGetApiException>

    /**
     * Synchronizes stored server trees with the parsed API.
     *
     * @param request desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a typed synchronization error.
     */
    public suspend fun syncApi(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, AutomatonGrabberSyncException>

    /**
     * Adds a mock after validating its response and project-wide identifier.
     *
     * @param mock mock to persist.
     * @param meta metadata required by the storage.
     * @return added mock or a typed addition error.
     */
    public suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberAddMockException>
}
