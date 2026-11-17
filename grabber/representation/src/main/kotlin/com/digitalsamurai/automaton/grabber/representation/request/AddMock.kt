package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData
import java.util.UUID

/**
 * @param id custom project-wide identifier or a generated identifier by default.
 * @param name human-readable mock name.
 * @param description optional mock description.
 * @param responseData concrete response returned by the mock.
 * @param responseId identifier of the parent API response.
 */
public data class AddMock(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String?,
    val responseData: MockResponseData,
    val responseId: String,
) : AutomatonGrabberRequest