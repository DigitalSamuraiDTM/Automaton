package com.digitalsamurai.automaton.saas.client.core.preferences

import kotlinx.browser.window
import org.w3c.dom.get
import org.w3c.dom.set

internal actual fun getStringNative(key: String): String? {
    return window.localStorage.get(key)
}

internal actual fun setStringNative(key: String, value: String) {
    window.localStorage.setItem(key, value)
}

internal actual fun getIntNative(key: String): Int? {
    return window.localStorage.getItem(key)?.toIntOrNull()
}

internal actual fun setIntNative(key: String, value: Int) {
    window.localStorage[key] = value.toString()
}