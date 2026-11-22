package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest

/**
 * TODO перевести адресацию на sealed class с вариантами выбора запроса по id
 * или бизнес-параметрам (serverUrl, path, type).
 *
 * @param serverUrl business key of the server that owns the request.
 * @param path current HTTP request path.
 * @param type current HTTP request method.
 * @param request new mutable request and response data; the stored business key and lifecycle status are preserved.
 */
public data class UpdateHttpRequest(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
    val request: ParsedApiRequest.Http,
) : AutomatonGrabberRequest
