package com.digitalsamurai.automaton.grabber.representation.exception.servers

/** Хранилище не смогло добавить сервер. */
public class AddServerStorageException(cause: Throwable) : AddServerException(
    message = "Unable to add the server to storage",
    cause = cause,
)
