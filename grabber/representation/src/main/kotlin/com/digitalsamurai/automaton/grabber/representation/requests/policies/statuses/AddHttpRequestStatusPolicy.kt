package com.digitalsamurai.automaton.grabber.representation.requests.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest

/**
 * Применяет политику статусов при добавлении HTTP-запроса.
 * Новый запрос всегда получает жизненный статус `ACTIVE`.
 *
 * @return копия HTTP-запроса со статусом `ACTIVE`.
 */
public fun ParsedApiRequest.Http.applyAddStatusPolicy(): ParsedApiRequest.Http {
    return copy(status = HttpRequestLifecycleStatus.ACTIVE)
}
