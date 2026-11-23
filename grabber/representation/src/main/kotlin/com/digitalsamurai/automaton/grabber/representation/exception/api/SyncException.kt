package com.digitalsamurai.automaton.grabber.representation.exception.api

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение операции синхронизации дерева API. */
public sealed class SyncException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
