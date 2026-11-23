package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeactivateServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberDeleteServerException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.request.AddServer
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateServer
import com.digitalsamurai.automaton.grabber.representation.request.DeleteServer
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabberServerInteractor<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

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
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return storage.addServer(request = request, meta = meta)
    }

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
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return storage.deleteServer(request = request, meta = meta)
    }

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
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return storage.deactivateServer(request = request, meta = meta)
    }
}
