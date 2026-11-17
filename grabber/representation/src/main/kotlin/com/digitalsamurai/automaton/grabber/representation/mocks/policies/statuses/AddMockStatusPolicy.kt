package com.digitalsamurai.automaton.grabber.representation.mocks.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus

/**
 * Применяет политику статусов при добавлении мока.
 * Новый мок всегда получает жизненный статус `ACTIVE` и статус валидации `VALID` независимо от входных значений.
 *
 * @return копия мока со статусами `ACTIVE` и `VALID`.
 */
public fun AutomatonGrabberMock.applyAddStatusPolicy(): AutomatonGrabberMock {
    return copy(
        status = AutomatonGrabberMockStatus(
            lifecycle = AutomatonGrabberMockLifecycleStatus.ACTIVE,
            validation = AutomatonGrabberMockValidationStatus.VALID,
        ),
    )
}
