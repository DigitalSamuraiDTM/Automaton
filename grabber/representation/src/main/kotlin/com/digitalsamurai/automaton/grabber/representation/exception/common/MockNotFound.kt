package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Мок с указанным идентификатором и привязкой к ответу не найден. */
public data class MockNotFound(
    val mockId: String,
    val responseId: String,
) : AutomatonGrabberException(
    message = "Mock '$mockId' linked to response '$responseId' was not found",
)
