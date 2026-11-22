package com.digitalsamurai.automaton.grabber.representation.request

/**
 * TODO перевести адресацию на sealed class с вариантами выбора существующего мока
 * по id или бизнес-параметрам.
 *
 * @param mockId identifier of the mock to deactivate.
 * @param responseId identifier of the current parent API response.
 * @param version version read by the caller and expected during deactivation.
 */
public data class DeactivateMock(
    val mockId: String,
    val responseId: String,
    val version: Long,
) : AutomatonGrabberRequest