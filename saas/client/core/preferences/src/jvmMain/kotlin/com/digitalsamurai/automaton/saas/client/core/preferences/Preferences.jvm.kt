package com.digitalsamurai.automaton.saas.client.core.preferences

import java.util.prefs.Preferences

private val prefs = Preferences.userRoot().node("automaton_saas_preferences")

internal actual fun getStringNative(key: String): String? {
    return prefs.get(key, null)
}

internal actual fun setStringNative(key: String, value: String) {
    prefs.put(key, value)
}

internal actual fun getIntNative(key: String): Int? {
    val num = prefs.getInt(key, Int.MIN_VALUE)
    return if (num == Int.MIN_VALUE) {
        null
    } else {
        num
    }
}

internal actual fun setIntNative(key: String, value: Int) {
    prefs.putInt(key, value)
}