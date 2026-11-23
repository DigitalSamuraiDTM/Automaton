package com.digitalsamurai.automaton.grabber.representation.exception.openapi

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Базовое исключение обработки OpenAPI-спецификации. */
public sealed class OpenApiException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause)
