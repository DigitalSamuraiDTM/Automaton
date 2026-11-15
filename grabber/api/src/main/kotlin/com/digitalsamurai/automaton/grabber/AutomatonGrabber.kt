package com.digitalsamurai.automaton.grabber

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorageMeta
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberSyncApiResult

public class AutomatonGrabber<M : AutomatonGrabberStorageMeta> internal constructor(
    private val storage: AutomatonGrabberStorage<M>,
) {

    /**
     * Synchronizes the parsed API and prints the persisted synchronization result.
     *
     * @param request desired API specification.
     * @param meta metadata required by the storage.
     * @return applied changes or a conflict without persisted changes.
     */
    public suspend fun sync(
        request: AutomatonGrabberParsedApi,
        meta: M,
    ): AutomatonGrabberSyncApiResult {
        val result = storage.syncApi(request = request, meta = meta)
        println("GRABBER SYNC RESULT: $result")
        return result
    }
}
