package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/** HTTP-запрос с указанными методом и путём не найден на сервере. */
public data class HttpRequestNotFound(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
) : AutomatonGrabberException(
    message = "HTTP $type request '$path' was not found on server '$serverUrl'",
)
