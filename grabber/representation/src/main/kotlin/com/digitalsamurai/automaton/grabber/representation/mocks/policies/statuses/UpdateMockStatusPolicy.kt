package com.digitalsamurai.automaton.grabber.representation.mocks.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus

/**
 * Применяет политику статусов при обновлении мока.
 * Изменение идентификаторов, названия или описания сохраняет оба текущих статуса.
 * Изменение данных ответа сохраняет жизненный статус и устанавливает статус валидации `VALID`.
 * Функция применяется только после успешной валидации новых данных ответа.
 *
 * @param current текущая сохранённая версия мока.
 * @return копия обновлённого мока со статусами, вычисленными по изменённым полям.
 */
public fun AutomatonGrabberMock.applyUpdateStatusPolicy(
    current: AutomatonGrabberMock,
): AutomatonGrabberMock {
    val updatedStatus = if (responseData == current.responseData) {
        current.status
    } else {
        current.status.copy(validation = AutomatonGrabberMockValidationStatus.VALID)
    }
    return copy(status = updatedStatus)
}
