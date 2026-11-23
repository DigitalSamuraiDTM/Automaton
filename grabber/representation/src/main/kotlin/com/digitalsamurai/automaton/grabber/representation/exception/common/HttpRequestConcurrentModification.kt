package com.digitalsamurai.automaton.grabber.representation.exception.common

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

/** HTTP-запрос или его дочерние узлы были изменены параллельной операцией. */
public data class HttpRequestConcurrentModification(
    val serverUrl: String,
    val path: String,
    val type: HttpRequestType,
) : AutomatonGrabberException(
    message = "HTTP $type request '$path' or its children changed during the operation on server '$serverUrl'",
)
