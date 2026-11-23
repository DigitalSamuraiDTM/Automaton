package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Хранилище не смогло удалить мок. */
public class DeleteMockStorageException(cause: Throwable) : DeleteMockException(
    message = "Unable to delete the mock from storage",
    cause = cause,
)
