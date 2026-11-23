package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции обновления HTTP-запроса. */
public sealed class UpdateHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
