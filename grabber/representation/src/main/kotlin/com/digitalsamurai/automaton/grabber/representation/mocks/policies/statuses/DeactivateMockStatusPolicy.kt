package com.digitalsamurai.automaton.grabber.representation.mocks.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus

/**
 * Применяет политику статусов при деактивации мока.
 * Жизненный статус переводится в `INACTIVE`, статус валидации и остальные поля сохраняются.
 * Повторная деактивация неактивного мока возвращает эквивалентную копию.
 *
 * @return копия мока с жизненным статусом `INACTIVE`.
 */
public fun AutomatonGrabberMock.applyDeactivateStatusPolicy(): AutomatonGrabberMock {
    return copy(
        status = status.copy(lifecycle = AutomatonGrabberMockLifecycleStatus.INACTIVE),
    )
}
