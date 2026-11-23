package com.digitalsamurai.automaton.grabber.representation.exception.requests

/** Хранилище не смогло обновить HTTP-запрос. */
public class UpdateHttpRequestStorageException(cause: Throwable) : UpdateHttpRequestException(
    message = "Unable to update the HTTP request in storage",
    cause = cause,
)
