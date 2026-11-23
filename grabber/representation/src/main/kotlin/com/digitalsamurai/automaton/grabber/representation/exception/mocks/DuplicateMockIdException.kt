package com.digitalsamurai.automaton.grabber.representation.exception.mocks

/** Мок с указанным идентификатором уже существует. */
public class DuplicateMockIdException(
    val mockId: String,
    cause: Throwable? = null,
) : AddMockException(
    message = "Mock identifier '$mockId' already exists",
    cause = cause,
)
