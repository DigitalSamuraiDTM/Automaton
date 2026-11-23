package com.digitalsamurai.automaton.grabber.representation.exception.mocks

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции обновления мока. */
public sealed class UpdateMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
