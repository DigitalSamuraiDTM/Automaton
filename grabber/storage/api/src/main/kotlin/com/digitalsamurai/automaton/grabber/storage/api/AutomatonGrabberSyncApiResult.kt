package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApiDiff

// TODO перевести на стандартный kotlin.Result<>
public sealed interface AutomatonGrabberSyncApiResult {

    public data class Applied(
        val diff: AutomatonGrabberParsedApiDiff,
    ) : AutomatonGrabberSyncApiResult

    public data class Conflict(
        val node: AutomatonGrabberNodeKey,
        val expectedVersion: Long?,
        val reason: String?,
    ) : AutomatonGrabberSyncApiResult
}
