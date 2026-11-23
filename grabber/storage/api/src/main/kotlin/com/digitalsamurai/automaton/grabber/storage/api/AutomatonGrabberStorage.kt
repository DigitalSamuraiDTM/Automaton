package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.api.GetApiException
import com.digitalsamurai.automaton.grabber.representation.exception.api.GetApiStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncConflictException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.InvalidResponse
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerManagedByIntegration
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.TeamAccessDenied
import com.digitalsamurai.automaton.grabber.representation.exception.common.UserActorRequired
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.AddMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DeactivateMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DeleteMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DuplicateMockIdException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.UpdateMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.AddHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeactivateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeleteHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DuplicateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.HttpRequestHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.ResponseHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.UpdateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.AddServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeactivateServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeleteServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DuplicateServerException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.ServerHasRequestsException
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
    @Throws(GetApiStorageException::class)
    public suspend fun getApi(
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi, GetApiException>

    /**
     * Synchronizes stored server trees with the parsed API.
     *
     * @param request command containing the desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a typed synchronization error.
     */
    @Throws(
        SyncConflictException::class,
        SyncStorageException::class,
    )
    public suspend fun syncApi(
        request: SyncApi,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, SyncException>

    /**
     * Adds an active manually managed server for the current user's team.
     *
     * @param request URL of the server to add.
     * @param meta metadata required by the storage.
     * @return added server or a typed uniqueness, actor or storage error.
     */
    @Throws(
        UserActorRequired::class,
        DuplicateServerException::class,
        AddServerStorageException::class,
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
        ServerNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        ServerHasRequestsException::class,
        ServerConcurrentModification::class,
        DeleteServerStorageException::class,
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
        ServerNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        ServerConcurrentModification::class,
        DeactivateServerStorageException::class,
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
        ServerNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        DuplicateHttpRequestException::class,
        ServerConcurrentModification::class,
        AddHttpRequestStorageException::class,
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
        ServerNotFound::class,
        HttpRequestNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        ResponseHasMocksException::class,
        HttpRequestConcurrentModification::class,
        UpdateHttpRequestStorageException::class,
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
        ServerNotFound::class,
        HttpRequestNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        HttpRequestHasMocksException::class,
        ServerConcurrentModification::class,
        HttpRequestConcurrentModification::class,
        DeleteHttpRequestStorageException::class,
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
        ServerNotFound::class,
        HttpRequestNotFound::class,
        TeamAccessDenied::class,
        UserActorRequired::class,
        ServerManagedByIntegration::class,
        HttpRequestConcurrentModification::class,
        DeactivateHttpRequestStorageException::class,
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
        ResponseNotFound::class,
        InvalidResponse::class,
        DuplicateMockIdException::class,
        ResponseConcurrentModification::class,
        AddMockStorageException::class,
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
        MockNotFound::class,
        ResponseNotFound::class,
        InvalidResponse::class,
        MockConcurrentModification::class,
        ResponseConcurrentModification::class,
        UpdateMockStorageException::class,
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
        ResponseNotFound::class,
        MockNotFound::class,
        MockConcurrentModification::class,
        DeactivateMockStorageException::class,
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
        ResponseNotFound::class,
        MockNotFound::class,
        MockConcurrentModification::class,
        DeleteMockStorageException::class,
    )
    public suspend fun deleteMock(
        request: DeleteMock,
        meta: M,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException>
}
