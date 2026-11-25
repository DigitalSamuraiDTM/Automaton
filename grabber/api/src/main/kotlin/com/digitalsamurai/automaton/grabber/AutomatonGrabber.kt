package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.exception.api.GetApiStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncConflictException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncStorageException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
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
     * @return applied changes.
     */
    @Throws(
        SyncConflictException::class,
        SyncStorageException::class,
    )
    public suspend fun sync(
        request: SyncApi,
        meta: M,
    ): AutomatonGrabberParsedApiDiff {
        return storage.syncApi(request = request, meta = meta)
    }

    /**
     * Reads the API tree with stable identifiers assigned to persisted responses.
     *
     * @param meta metadata required by the storage.
     * @return stored API representation.
     */
    @Throws(GetApiStorageException::class)
    public suspend fun getApi(
        meta: M,
    ): AutomatonGrabberParsedApi {
        return storage.getApi(meta)
    }

    /**
     * Closes the storage and its resources.
     *
     * @return Unit after the storage is closed.
     */
    override fun close() {
        storage.close()
    }

    /** Provides server-specific operations without mixing them with API synchronization. */
    public val servers: AutomatonGrabberServerInteractor<M> = AutomatonGrabberServerInteractor(storage)

    /** Provides HTTP-request-specific operations without mixing them with API synchronization. */
    public val request: AutomatonGrabberHttpRequestInteractor<M> =
        AutomatonGrabberHttpRequestInteractor(storage)

    /** Provides mock-specific operations without mixing them with API synchronization. */
    public val mocks: AutomatonGrabberMockInteractor<M> = AutomatonGrabberMockInteractor(storage)
}
