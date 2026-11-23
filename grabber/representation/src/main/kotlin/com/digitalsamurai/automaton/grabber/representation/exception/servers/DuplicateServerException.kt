package com.digitalsamurai.automaton.grabber.representation.exception.servers

/** Сервер с указанным URL уже существует в текущей команде. */
public class DuplicateServerException(
    val url: String,
    cause: Throwable? = null,
) : AddServerException(
    message = "Server '$url' already exists in the current team",
    cause = cause,
)
