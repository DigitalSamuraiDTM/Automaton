package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Сервер был изменён или удалён параллельно с изменением дерева его HTTP-запросов. */
public data class ServerConcurrentModification(
    val serverUrl: String,
) : AutomatonGrabberException(
    message = "Server '$serverUrl' was changed or deleted while modifying its HTTP request tree",
)
