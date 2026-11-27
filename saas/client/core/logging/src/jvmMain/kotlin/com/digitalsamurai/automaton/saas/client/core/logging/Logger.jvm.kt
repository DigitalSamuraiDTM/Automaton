package com.digitalsamurai.automaton.saas.client.core.logging

internal actual fun errorLog(tag: String, message: String) {
    println("$tag: $message")
}

internal actual fun debugLog(tag: String, message: String) {
    println("$tag: $message")
}

internal actual fun warningLog(tag: String, message: String) {
    println("$tag: $message")
}

internal actual fun infoLog(tag: String, message: String) {
    println("$tag: $message")
}

//TODO: migrate to log4j2
