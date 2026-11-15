package com.digitalsamurai.automaton.grabber.storage.api

public data class AutomatonGrabberInsertResult(
    val servers: List<Server>,
) {

    public data class Server(
        val url: String,
        val status: Status,
        val insertedNodeCount: Int,
        val totalNodeCount: Int,
        val error: String?,
    )

    public enum class Status {
        INSERTED,
        PARTIALLY_INSERTED,
        NOT_INSERTED,
    }
}
