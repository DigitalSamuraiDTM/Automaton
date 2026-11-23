package com.digitalsamurai.automaton.grabber.representation.exception.mocks

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции добавления мока. */
public sealed class AddMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
