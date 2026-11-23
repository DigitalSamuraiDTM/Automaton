package com.digitalsamurai.automaton.grabber.representation.exception.servers

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции деактивации сервера. */
public sealed class DeactivateServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
