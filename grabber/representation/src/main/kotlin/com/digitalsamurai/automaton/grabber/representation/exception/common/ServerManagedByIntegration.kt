package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Сервер управляется API-интеграцией, поэтому ручное изменение его дерева запрещено. */
public data class ServerManagedByIntegration(
    val serverUrl: String,
) : AutomatonGrabberException(
    message = "Server '$serverUrl' and its tree cannot be managed manually while API-managed",
)
