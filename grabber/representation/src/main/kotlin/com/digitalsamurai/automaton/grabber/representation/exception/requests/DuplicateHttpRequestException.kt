package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/** HTTP-запрос с такими методом и путём уже существует на сервере. */
public class DuplicateHttpRequestException(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
    cause: Throwable? = null,
) : AddHttpRequestException(
    message = "HTTP $type request '$path' already exists on server '$serverUrl'",
    cause = cause,
)
