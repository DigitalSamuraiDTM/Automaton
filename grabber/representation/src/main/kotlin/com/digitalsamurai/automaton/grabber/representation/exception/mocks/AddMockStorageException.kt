package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Хранилище не смогло добавить мок. */
public class AddMockStorageException(cause: Throwable) : AddMockException(
    message = "Unable to add the mock to storage",
    cause = cause,
)
