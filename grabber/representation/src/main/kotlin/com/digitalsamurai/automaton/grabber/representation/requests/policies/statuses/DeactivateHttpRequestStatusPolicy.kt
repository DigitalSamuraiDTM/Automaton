package com.digitalsamurai.automaton.grabber.representation.requests.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest

/**
 * Применяет политику статусов при ручной деактивации HTTP-запроса.
 * Запрос переводится в жизненный статус `INACTIVE`; остальные поля не изменяются.
 *
 * @return копия HTTP-запроса со статусом `INACTIVE`.
 */
public fun ParsedApiRequest.Http.applyDeactivateStatusPolicy(): ParsedApiRequest.Http {
    return copy(status = LifecycleStatus.INACTIVE)
}
