package com.digitalsamurai.automaton.saas.client.core.logging


public class LoggerFactory {

    public fun build(tag: String): Logger {
        return LoggerImpl(tag, true)
    }
}

public interface Logger {
    public fun d(message: String)

    public fun w(message: String)
    public fun e(message: String, throwable: Throwable? = null)
    public fun i(message: String)
}

internal class LoggerImpl(
    private val tag: String,
    private val debugLogAvailable: Boolean,
): Logger {
    override fun d(message: String) {
        if (debugLogAvailable) debugLog(tag, message)
    }

    override fun w(message: String) {
        warningLog(tag, message)
    }

    override fun e(message: String, throwable: Throwable?) {
        val errorMessage = "$message\nException: $throwable"
        errorLog(tag, errorMessage)
    }

    override fun i(message: String) {
        infoLog(tag, message)
    }
}

internal expect fun errorLog(tag: String, message: String)

internal expect fun debugLog(tag: String, message: String)

internal expect fun warningLog(tag: String, message: String)

internal expect fun infoLog(tag: String, message: String)