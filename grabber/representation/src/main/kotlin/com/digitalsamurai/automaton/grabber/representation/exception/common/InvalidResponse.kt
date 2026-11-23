package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Мок не соответствует актуальной схеме ответа, к которому он привязан. */
public data class InvalidResponse(
    val mockId: String,
    val responseId: String,
    val details: List<String>,
) : AutomatonGrabberException(
    message = "Mock '$mockId' does not match response '$responseId'",
)
