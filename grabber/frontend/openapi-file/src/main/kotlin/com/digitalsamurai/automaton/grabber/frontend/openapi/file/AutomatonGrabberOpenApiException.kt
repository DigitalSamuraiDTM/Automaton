package com.digitalsamurai.automaton.grabber.frontend.openapi.file

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException

public sealed class AutomatonGrabberOpenApiException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class InvalidDocument(cause: Throwable) : AutomatonGrabberOpenApiException(
        message = "Unable to parse or map the OpenAPI document",
        cause = cause,
    )
}
