package com.digitalsamurai.automaton.grabber.representation.exception.requests

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции удаления HTTP-запроса. */
public sealed class DeleteHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
