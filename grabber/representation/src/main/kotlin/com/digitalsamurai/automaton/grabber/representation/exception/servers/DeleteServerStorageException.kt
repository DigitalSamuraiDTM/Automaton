package com.digitalsamurai.automaton.grabber.representation.exception.servers

/** Хранилище не смогло удалить сервер. */
public class DeleteServerStorageException(cause: Throwable) : DeleteServerException(
    message = "Unable to delete the server from storage",
    cause = cause,
)
