package com.digitalsamurai.automaton.grabber.representation.servers.policies.statuses

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ServerLifecycleStatus

/**
 * Применяет политику статусов при добавлении сервера.
 * Новый сервер всегда получает жизненный статус `ACTIVE`.
 *
 * @return копия сервера со статусом `ACTIVE`.
 */
public fun AutomatonGrabberParsedApi.Server.applyAddStatusPolicy(): AutomatonGrabberParsedApi.Server {
    return copy(status = ServerLifecycleStatus.ACTIVE)
}
