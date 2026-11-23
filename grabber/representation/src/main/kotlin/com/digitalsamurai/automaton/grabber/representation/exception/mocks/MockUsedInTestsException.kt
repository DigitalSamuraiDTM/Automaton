package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Мок используется в тестах Automaton Creator и не может быть удалён. */
public data class MockUsedInTestsException(
    val mockId: String,
) : DeleteMockException(
    message = "Mock '$mockId' is used by Automaton Creator tests",
)
