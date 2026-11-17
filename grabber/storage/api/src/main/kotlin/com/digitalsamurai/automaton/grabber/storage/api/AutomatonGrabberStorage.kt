package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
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
    @Throws(AutomatonGrabberGetApiException.Storage::class)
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
    @Throws(
        AutomatonGrabberSyncException.Conflict::class,
        AutomatonGrabberSyncException.Storage::class,
    )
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
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>

    /**
     * Updates an existing mock after validating it against its current parent response.
     *
     * @param mock existing mock identifiers and new mutable content.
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
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>

    /**
     * Deactivates an existing mock by applying the domain deactivation policy.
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
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>
}
