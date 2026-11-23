package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции деактивации HTTP-запроса. */
public sealed class DeactivateHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
