package com.digitalsamurai.automaton.grabber.representation.exception.mocks

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции удаления мока. */
public sealed class DeleteMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
