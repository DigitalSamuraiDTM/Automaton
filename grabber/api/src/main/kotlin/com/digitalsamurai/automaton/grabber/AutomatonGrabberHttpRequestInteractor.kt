package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateHttpRequestException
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
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return storage.deactivateHttpRequest(request = request, meta = meta)
    }
}
