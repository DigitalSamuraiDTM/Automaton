package com.digitalsamurai.automaton.grabber.representation.request

/**
 * @param mockId identifier of the mock to delete.
 * @param responseId identifier of the current parent API response.
 * @param version version read by the caller and expected during deletion.
 */
public data class DeleteMock(
    val mockId: String,
    val responseId: String,
    val version: Long,
) : AutomatonGrabberRequest
