package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.AddServer
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateServer
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.grabber.representation.request.DeleteServer
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.representation.request.UpdateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.UpdateMock

public interface AutomatonGrabberStorageMeta

public interface AutomatonGrabberStorage<M : AutomatonGrabberStorageMeta> : AutoCloseable {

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
     * @param request command containing the desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a typed synchronization error.
     */
    @Throws(
        AutomatonGrabberSyncException.Conflict::class,
        AutomatonGrabberSyncException.Storage::class,
    )
    public suspend fun syncApi(
        request: SyncApi,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, AutomatonGrabberSyncException>

    /**
     * Adds an active manually managed server for the current user's team.
     *
     * @param request URL of the server to add.
     * @param meta metadata required by the storage.
     * @return added server or a typed uniqueness, actor or storage error.
     */
    @Throws(
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberAddServerException.DuplicateServer::class,
        AutomatonGrabberAddServerException.Storage::class,
    )
    public suspend fun addServer(
        request: AddServer,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException>

    /**
     * Deletes a manually managed server only when it has no HTTP requests.
     *
     * @param request server URL business key.
     * @param meta metadata required by the storage.
     * @return deleted server or a typed dependency, access, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberDeleteServerException.HasRequests::class,
        AutomatonGrabberException.ServerConcurrentModification::class,
        AutomatonGrabberDeleteServerException.Storage::class,
    )
    public suspend fun deleteServer(
        request: DeleteServer,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException>

    /**
     * Deactivates a server, its HTTP requests and all dependent mocks in one transaction.
     *
     * @param request server URL business key.
     * @param meta metadata required by the storage.
     * @return inactive server tree or a typed access, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberException.ServerConcurrentModification::class,
        AutomatonGrabberDeactivateServerException.Storage::class,
    )
    public suspend fun deactivateServer(
        request: DeactivateServer,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException>

    /**
     * Adds an HTTP request after enforcing manual management and team ownership policies.
     *
     * @param request parent server business key and HTTP request to add.
     * @param meta metadata required by the storage.
     * @return active HTTP request with persisted response identifiers or a typed error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberAddHttpRequestException.DuplicateRequest::class,
        AutomatonGrabberException.ServerConcurrentModification::class,
        AutomatonGrabberAddHttpRequestException.Storage::class,
    )
    public suspend fun addHttpRequest(
        request: AddHttpRequest,
        meta: M,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException>

    /**
     * Updates an HTTP request and marks all dependent mocks as requiring validation.
     *
     * @param request current HTTP request business key and new mutable request data.
     * @param meta metadata required by the storage.
     * @return updated HTTP request with persisted response identifiers or a typed error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.HttpRequestNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberUpdateHttpRequestException.ResponseHasMocks::class,
        AutomatonGrabberException.HttpRequestConcurrentModification::class,
        AutomatonGrabberUpdateHttpRequestException.Storage::class,
    )
    public suspend fun updateHttpRequest(
        request: UpdateHttpRequest,
        meta: M,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException>

    /**
     * Deletes an HTTP request and its responses only when no mocks depend on them.
     *
     * @param request HTTP request business key.
     * @param meta metadata required by the storage.
     * @return deleted HTTP request or a typed dependency, access or storage error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.HttpRequestNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberDeleteHttpRequestException.HasMocks::class,
        AutomatonGrabberException.ServerConcurrentModification::class,
        AutomatonGrabberException.HttpRequestConcurrentModification::class,
        AutomatonGrabberDeleteHttpRequestException.Storage::class,
    )
    public suspend fun deleteHttpRequest(
        request: DeleteHttpRequest,
        meta: M,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException>

    /**
     * Deactivates an HTTP request and all child mocks in one transaction.
     *
     * @param request HTTP request business key.
     * @param meta metadata required by the storage.
     * @return inactive HTTP request or a typed access, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberException.HttpRequestNotFound::class,
        AutomatonGrabberException.TeamAccessDenied::class,
        AutomatonGrabberException.UserActorRequired::class,
        AutomatonGrabberException.ServerManagedByIntegration::class,
        AutomatonGrabberException.HttpRequestConcurrentModification::class,
        AutomatonGrabberDeactivateHttpRequestException.Storage::class,
    )
    public suspend fun deactivateHttpRequest(
        request: DeactivateHttpRequest,
        meta: M,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException>

    /**
     * Adds a mock after validating its response and project-wide identifier.
     *
     * @param request data required to create the mock.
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
        request: AddMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>

    /**
     * Updates an existing mock after validating it against its current parent response.
     *
     * @param request mock identifiers, expected version and new mutable content.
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
        request: UpdateMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>

    /**
     * Deactivates an existing mock by applying the domain deactivation policy.
     *
     * @param request mock identifiers and the version expected by the caller.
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
        request: DeactivateMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>

    /**
     * Deletes an existing mock only when its version still matches the caller's snapshot.
     *
     * @param request mock identifiers and the version expected by the caller.
     * @param meta metadata required by the storage.
     * @return deleted mock or a typed lookup, concurrency or storage error.
     */
    @Throws(
        AutomatonGrabberException.ResponseNotFound::class,
        AutomatonGrabberException.MockNotFound::class,
        AutomatonGrabberException.MockConcurrentModification::class,
        AutomatonGrabberDeleteMockException.Storage::class,
    )
    public suspend fun deleteMock(
        request: DeleteMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>
}
