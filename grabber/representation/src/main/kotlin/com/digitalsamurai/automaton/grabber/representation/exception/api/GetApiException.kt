package com.digitalsamurai.automaton.grabber.representation.exception.api

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции чтения дерева API. */
public sealed class GetApiException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
