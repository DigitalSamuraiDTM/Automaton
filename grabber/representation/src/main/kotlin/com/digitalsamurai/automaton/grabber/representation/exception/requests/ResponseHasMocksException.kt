package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/** Ответ нельзя удалить при обновлении запроса, пока от него зависят моки. */
public data class ResponseHasMocksException(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
    val statusCode: Int,
) : UpdateHttpRequestException(
    message = "Response '$statusCode' of HTTP $type request '$path' on server '$serverUrl' " +
        "cannot be removed while mocks depend on it",
)
