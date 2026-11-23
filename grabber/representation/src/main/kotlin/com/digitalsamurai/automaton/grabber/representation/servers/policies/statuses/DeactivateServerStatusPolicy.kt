package com.digitalsamurai.automaton.grabber.representation.servers.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ServerLifecycleStatus

/**
 * Применяет политику статусов при деактивации сервера.
 * Сервер переводится в `INACTIVE`; его имя, URL и запросы сохраняются.
 *
 * @return копия сервера со статусом `INACTIVE`.
 */
public fun AutomatonGrabberParsedApi.Server.applyDeactivateStatusPolicy(): AutomatonGrabberParsedApi.Server {
    return copy(status = ServerLifecycleStatus.INACTIVE)
}
