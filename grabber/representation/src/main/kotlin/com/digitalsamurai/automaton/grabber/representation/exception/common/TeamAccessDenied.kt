package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException

/** Команда пользователя не является владельцем сервера и не может управлять им вручную. */
public data class TeamAccessDenied(
    val serverUrl: String,
) : AutomatonGrabberException(
    message = "Only the team that owns server '$serverUrl' can manually manage it",
)
