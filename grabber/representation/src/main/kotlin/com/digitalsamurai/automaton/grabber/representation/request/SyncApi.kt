package com.digitalsamurai.automaton.grabber.representation.request

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi

/**
 * @param parsedApi desired API specification.
 */
public data class SyncApi(
    val parsedApi: AutomatonGrabberParsedApi,
) : AutomatonGrabberRequest
