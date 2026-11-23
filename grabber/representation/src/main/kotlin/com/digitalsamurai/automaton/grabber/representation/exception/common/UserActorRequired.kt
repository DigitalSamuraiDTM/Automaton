package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Ручная операция над сервером доступна только пользователю, а не интеграции. */
public data class UserActorRequired(
    val serverUrl: String,
) : AutomatonGrabberException(
    message = "Only a user can manually manage server '$serverUrl'",
)
