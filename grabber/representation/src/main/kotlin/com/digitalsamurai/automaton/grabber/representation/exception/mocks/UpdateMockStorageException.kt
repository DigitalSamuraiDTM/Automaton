package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Хранилище не смогло обновить мок. */
public class UpdateMockStorageException(cause: Throwable) : UpdateMockException(
    message = "Unable to update the mock in storage",
    cause = cause,
)
