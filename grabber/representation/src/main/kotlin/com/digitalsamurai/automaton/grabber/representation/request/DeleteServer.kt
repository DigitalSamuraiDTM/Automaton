package com.digitalsamurai.automaton.grabber.representation.request

/**
 * TODO перевести адресацию на sealed class с вариантами выбора сервера по id или URL.
 *
 * @param url URL of the server to delete.
 */
public data class DeleteServer(
    val url: String,
) : AutomatonGrabberRequest
