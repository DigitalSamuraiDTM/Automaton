package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/**
 * TODO перевести адресацию на sealed class с вариантами выбора запроса по id
 * или бизнес-параметрам (serverUrl, path, type).
 *
 * @param serverUrl business key of the server that owns the request.
 * @param path HTTP request path.
 * @param type HTTP request method.
 */
public data class DeactivateHttpRequest(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
) : AutomatonGrabberRequest
