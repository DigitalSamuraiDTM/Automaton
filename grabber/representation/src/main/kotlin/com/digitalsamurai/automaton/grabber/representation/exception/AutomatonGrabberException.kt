package com.digitalsamurai.automaton.grabber.representation.exception

/** Базовое исключение для всех типизированных ошибок Automaton Grabber. */
public abstract class AutomatonGrabberException(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)
