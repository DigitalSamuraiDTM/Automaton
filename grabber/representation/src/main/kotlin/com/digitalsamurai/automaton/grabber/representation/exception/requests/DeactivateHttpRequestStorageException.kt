package com.digitalsamurai.automaton.grabber.representation.exception.requests

/** Хранилище не смогло деактивировать HTTP-запрос. */
public class DeactivateHttpRequestStorageException(cause: Throwable) : DeactivateHttpRequestException(
    message = "Unable to deactivate the HTTP request in storage",
    cause = cause,
)
