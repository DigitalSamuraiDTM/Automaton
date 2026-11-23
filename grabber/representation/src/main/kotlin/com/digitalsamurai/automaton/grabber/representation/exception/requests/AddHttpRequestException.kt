package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции добавления HTTP-запроса. */
public sealed class AddHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
