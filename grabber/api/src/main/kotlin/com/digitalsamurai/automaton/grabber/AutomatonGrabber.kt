package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberInsertResult
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta

public class AutomatonGrabber<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Prints the currently stored API and inserts the new server trees.
     *
     * @param request parsed API specification.
     * @param meta metadata required by the storage.
     * @return insertion status of every server tree.
     */
    public suspend fun sync(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberInsertResult {
        val currentApi = storage.getApi(meta)
        println("GRABBER CURRENT API: $currentApi")
        return storage.insertApi(request = request, meta = meta)
    }
}
