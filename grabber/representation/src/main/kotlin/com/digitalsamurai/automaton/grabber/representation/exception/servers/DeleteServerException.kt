package com.digitalsamurai.automaton.grabber.representation.exception.servers

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции удаления сервера. */
public sealed class DeleteServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
