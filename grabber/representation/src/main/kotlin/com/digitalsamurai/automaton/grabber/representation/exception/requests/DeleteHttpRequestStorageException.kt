package com.digitalsamurai.automaton.grabber.representation.exception.requests

/** Хранилище не смогло удалить HTTP-запрос. */
public class DeleteHttpRequestStorageException(cause: Throwable) : DeleteHttpRequestException(
    message = "Unable to delete the HTTP request from storage",
    cause = cause,
)
