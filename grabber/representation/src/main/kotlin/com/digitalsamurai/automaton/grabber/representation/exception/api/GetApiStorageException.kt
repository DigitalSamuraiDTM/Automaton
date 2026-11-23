package com.digitalsamurai.automaton.grabber.representation.exception.api

/** Хранилище не смогло прочитать дерево API. */
public class GetApiStorageException(cause: Throwable) : GetApiException(
    message = "Unable to read the API from storage",
    cause = cause,
)
