package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi

public interface AutomatonGrabberStorageMeta

public interface AutomatonGrabberStorage<M : AutomatonGrabberStorageMeta> {

    /**
     * Reads all server trees available in the storage scope.
     *
     * @param meta metadata defining the storage scope.
     * @return parsed API representation reconstructed from stored server trees.
     */
    public suspend fun getApi(meta: M): AutomatonGrabberParsedApi

    /**
     * Synchronizes stored server trees with the parsed API.
     *
     * @param request desired API specification.
     * @param meta metadata required by the storage.
     * @return applied node changes or a conflict without any persisted changes.
     */
    public suspend fun syncApi(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberSyncApiResult
}
