package com.digitalsamurai.automaton.grabber.representation.exception.servers

/** Сервер нельзя удалить, пока от него зависят HTTP-запросы. */
public data class ServerHasRequestsException(
    val url: String,
) : DeleteServerException(
    message = "Server '$url' cannot be deleted while HTTP requests depend on it",
)
