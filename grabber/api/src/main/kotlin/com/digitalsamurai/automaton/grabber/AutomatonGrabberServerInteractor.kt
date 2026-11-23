package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerManagedByIntegration
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.TeamAccessDenied
import com.digitalsamurai.automaton.grabber.representation.exception.common.UserActorRequired
import com.digitalsamurai.automaton.grabber.representation.exception.servers.AddServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeactivateServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeleteServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DuplicateServerException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.ServerHasRequestsException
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
        UserActorRequired::class,
        DuplicateServerException::class,
        AddServerStorageException::class,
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
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return storage.deactivateServer(request = request, meta = meta)
    }
}
