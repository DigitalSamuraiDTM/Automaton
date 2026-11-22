package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabber<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) : AutoCloseable {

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
        request: SyncApi,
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
     * Adds an HTTP request to a manually managed server owned by the user's team.
     *
     * @param request parent server business key and HTTP request to add.
     * @param meta metadata required by the storage.
     * @return active HTTP request with persisted response identifiers or a typed error.
     */
    @Throws(
        AutomatonGrabberException.ServerNotFound::class,
        AutomatonGrabberAddHttpRequestException.TeamAccessDenied::class,
        AutomatonGrabberAddHttpRequestException.UserActorRequired::class,
        AutomatonGrabberAddHttpRequestException.ServerManagedByIntegration::class,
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
     * Closes the storage and its resources.
     *
     * @return Unit after the storage is closed.
     */
    override fun close() {
        storage.close()
    }

    /** Provides mock-specific operations without mixing them with API synchronization. */
    public val mockInteractor: AutomatonGrabberMockInteractor<M> = AutomatonGrabberMockInteractor(storage)
}
