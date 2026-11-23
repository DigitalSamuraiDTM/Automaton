package com.digitalsamurai.automaton.grabber.representation.exception.mocks

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции деактивации мока. */
public sealed class DeactivateMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
