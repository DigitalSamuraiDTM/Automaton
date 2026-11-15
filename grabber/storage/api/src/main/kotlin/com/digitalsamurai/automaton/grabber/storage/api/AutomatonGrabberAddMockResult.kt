package com.digitalsamurai.automaton.grabber.storage.api

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberMock

public sealed interface AutomatonGrabberAddMockResult {

    public data class Added(
        val mock: AutomatonGrabberMock,
    ) : AutomatonGrabberAddMockResult

    public data class Conflict(
        val mockId: String,
        val reason: Reason,
        val details: List<String> = emptyList(),
    ) : AutomatonGrabberAddMockResult {

        public enum class Reason {
            RESPONSE_NOT_FOUND,
            INVALID_RESPONSE,
            DUPLICATE_ID,
            RESPONSE_CONCURRENT_MODIFICATION,
        }
    }
}
