package com.digitalsamurai.automaton.grabber.representation.mocks.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock

/**
 * Изменения мока, определённые политикой деактивации.
 */
public data class AutomatonGrabberMockDeactivation(
    val lifecycle: LifecycleStatus,
)

/**
 * Применяет политику статусов при деактивации мока.
 * Жизненный статус переводится в `INACTIVE`; остальные поля документа не затрагиваются.
 *
 * @return набор изменений, который хранилище должно применить к моку.
 */
public fun DeactivateMock.applyDeactivateStatusPolicy(): AutomatonGrabberMockDeactivation {
    return AutomatonGrabberMockDeactivation(
        lifecycle = LifecycleStatus.INACTIVE,
    )
}
