package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerManagedByIntegration
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.TeamAccessDenied
import com.digitalsamurai.automaton.grabber.representation.exception.common.UserActorRequired
import com.digitalsamurai.automaton.grabber.representation.exception.requests.AddHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeactivateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeleteHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DuplicateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.HttpRequestHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.ResponseHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.UpdateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.UpdateHttpRequest
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabberHttpRequestInteractor<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Adds an HTTP request to a manually managed server owned by the user's team.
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
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return storage.addHttpRequest(request = request, meta = meta)
    }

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
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return storage.updateHttpRequest(request = request, meta = meta)
    }

    /**
     * Deletes an HTTP request and its responses when no mocks depend on them.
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
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return storage.deleteHttpRequest(request = request, meta = meta)
    }

    /**
     * Deactivates an HTTP request and cascades inactive status to all child mocks.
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
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return storage.deactivateHttpRequest(request = request, meta = meta)
    }
}
