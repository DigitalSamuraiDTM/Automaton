package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Мок был изменён или удалён параллельной операцией. */
public data class MockConcurrentModification(
    val mockId: String,
    val responseId: String,
) : AutomatonGrabberException(
    message = "Mock '$mockId' was changed or deleted while updating it",
)
