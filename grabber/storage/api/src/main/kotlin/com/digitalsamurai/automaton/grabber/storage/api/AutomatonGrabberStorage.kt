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
     * Inserts independent server trees from the parsed API.
     *
     * @param request parsed API specification.
     * @param meta metadata required by the storage.
     * @return insertion status of every server tree, including partial writes.
     */
    public suspend fun insertApi(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberInsertResult
}
