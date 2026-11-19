package com.digitalsamurai.automaton.grabber.representation.mocks.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus

/**
 * Применяет политику статусов мока при изменении или деактивации родительского HTTP-запроса.
 * Жизненный статус мока сохраняется, а валидация переводится в `REQUIRES_VALIDATION`.
 *
 * @return копия мока, требующего повторной валидации.
 */
public fun AutomatonGrabberMock.applyRequestChangeStatusPolicy(): AutomatonGrabberMock {
    return copy(
        status = status.copy(validation = AutomatonGrabberMockValidationStatus.REQUIRES_VALIDATION),
    )
}
