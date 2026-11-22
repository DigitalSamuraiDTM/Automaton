package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData

/**
 * TODO перевести адресацию на sealed class с вариантами выбора существующего мока
 * по id или бизнес-параметрам.
 *
 * @param mockId identifier of the mock to update.
 * @param responseId identifier of the current parent API response.
 * @param version version read by the caller and expected during the update.
 * @param name new human-readable mock name.
 * @param description new optional mock description.
 * @param responseData new concrete response returned by the mock.
 */
public data class UpdateMock(
    val mockId: String,
    val responseId: String,
    val version: Long,
    val name: String,
    val description: String?,
    val responseData: MockResponseData,
) : AutomatonGrabberRequest
