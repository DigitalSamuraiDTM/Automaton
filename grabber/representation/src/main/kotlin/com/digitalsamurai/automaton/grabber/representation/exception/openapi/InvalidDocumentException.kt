package com.digitalsamurai.automaton.grabber.representation.exception.openapi

/** OpenAPI-документ не удалось прочитать или преобразовать во внутреннее представление. */
public class InvalidDocumentException(cause: Throwable) : OpenApiException(
    message = "Unable to parse or map the OpenAPI document",
    cause = cause,
)
