package com.digitalsamurai.automaton.grabber.representation.requests.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus

/**
 * Действие, разрешённое политикой при удалении HTTP-запроса из спецификации.
 */
public enum class HttpRequestRemovalAction {
    DELETE,
    DEACTIVATE,
}

/**
 * Определяет действие при удалении HTTP-запроса из спецификации.
 * Запрос без моков удаляется. Запрос с моками сохраняется и переводится в `INACTIVE`,
 * чтобы не разрушить связи моков с его ответами.
 *
 * @param hasMocks признак наличия моков хотя бы у одного ответа запроса.
 * @return удаление запроса или его деактивация.
 */
public fun LifecycleStatus.resolveRemovalStatusPolicy(
    hasMocks: Boolean,
): HttpRequestRemovalAction {
    return if (hasMocks) {
        HttpRequestRemovalAction.DEACTIVATE
    } else {
        HttpRequestRemovalAction.DELETE
    }
}
