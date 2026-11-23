package com.digitalsamurai.automaton.grabber.representation.request

/**
 * @param url URL of the server to add.
 */
public data class AddServer(
    val url: String,
) : AutomatonGrabberRequest
