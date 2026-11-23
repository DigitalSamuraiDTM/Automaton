package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Ответ был изменён или удалён параллельно с изменением связанного мока. */
public data class ResponseConcurrentModification(
    val mockId: String,
    val responseId: String,
) : AutomatonGrabberException(
    message = "Response '$responseId' was changed or deleted while modifying mock '$mockId'",
)
