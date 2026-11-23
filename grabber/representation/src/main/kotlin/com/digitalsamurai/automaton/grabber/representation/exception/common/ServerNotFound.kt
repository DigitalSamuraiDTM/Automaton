package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Сервер с указанным URL не найден. */
public data class ServerNotFound(
    val serverUrl: String,
) : AutomatonGrabberException(
    message = "Server '$serverUrl' was not found",
)
