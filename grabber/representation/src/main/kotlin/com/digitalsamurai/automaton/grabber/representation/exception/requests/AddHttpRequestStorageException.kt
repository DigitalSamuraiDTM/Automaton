package com.digitalsamurai.automaton.grabber.representation.exception.requests

/** Хранилище не смогло добавить HTTP-запрос. */
public class AddHttpRequestStorageException(cause: Throwable) : AddHttpRequestException(
    message = "Unable to add the HTTP request to storage",
    cause = cause,
)
