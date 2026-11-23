package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Ответ, к которому относится операция с моком, не найден. */
public data class ResponseNotFound(
    val mockId: String,
    val responseId: String,
    val details: List<String>,
) : AutomatonGrabberException(
    message = "Response '$responseId' was not found for mock '$mockId'",
)
