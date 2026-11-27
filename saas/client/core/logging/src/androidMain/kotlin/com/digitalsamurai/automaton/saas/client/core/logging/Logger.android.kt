package com.digitalsamurai.automaton.saas.client.core.logging

import android.util.Log

internal actual fun errorLog(tag: String, message: String) {
    Log.e(tag, message)
}

internal actual fun debugLog(tag: String, message: String) {
    Log.d(tag, message)
}

internal actual fun warningLog(tag: String, message: String) {
    Log.w(tag, message)
}

internal actual fun infoLog(tag: String, message: String) {
    Log.i(tag, message)
}