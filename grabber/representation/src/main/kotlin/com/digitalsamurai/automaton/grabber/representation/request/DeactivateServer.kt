package com.digitalsamurai.automaton.grabber.representation.request

/**
 * TODO перевести адресацию на sealed class с вариантами выбора сервера по id или URL.
 *
 * @param url URL of the server to deactivate.
 */
public data class DeactivateServer(
    val url: String,
) : AutomatonGrabberRequest
