package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest

/**
 * @param serverUrl business key of the server that owns the new request.
 * @param request HTTP request and response schemas to add.
 */
public data class AddHttpRequest(
    val serverUrl: String,
    val request: ParsedApiRequest.Http,
) : AutomatonGrabberRequest
