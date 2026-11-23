package com.digitalsamurai.automaton.grabber.representation.exception.servers

/** Хранилище не смогло деактивировать сервер. */
public class DeactivateServerStorageException(cause: Throwable) : DeactivateServerException(
    message = "Unable to deactivate the server in storage",
    cause = cause,
)
