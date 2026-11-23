package com.digitalsamurai.automaton.grabber.representation.exception.servers

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции добавления сервера. */
public sealed class AddServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
