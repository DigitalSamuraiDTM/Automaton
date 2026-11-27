package com.digitalsamurai.automaton.saas.client.core.logging

public fun <T> Result<T>.logError(message: String, logger: Logger): Result<T> {
    exceptionOrNull()?.let {
        logger.e(message, it)
    }
    return this
}