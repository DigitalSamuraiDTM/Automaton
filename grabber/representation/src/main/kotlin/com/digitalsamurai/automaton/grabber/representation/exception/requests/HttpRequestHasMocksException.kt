package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/** HTTP-запрос нельзя удалить, пока от него зависят моки. */
public data class HttpRequestHasMocksException(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
) : DeleteHttpRequestException(
    message = "HTTP $type request '$path' on server '$serverUrl' cannot be deleted while mocks depend on it",
)
