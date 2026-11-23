package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Хранилище не смогло деактивировать мок. */
public class DeactivateMockStorageException(cause: Throwable) : DeactivateMockException(
    message = "Unable to deactivate the mock in storage",
    cause = cause,
)
