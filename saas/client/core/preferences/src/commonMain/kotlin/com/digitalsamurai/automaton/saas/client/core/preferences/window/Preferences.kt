package com.digitalsamurai.automaton.saas.client.core.preferences


public object Preferences {
    public fun string(key: String): String? {
        return getStringNative(key)
    }

    public fun string(key: String, value: String) {
        setStringNative(key, value)
    }

    public fun int(key: String): Int? {
        return getIntNative(key)
    }

    public fun int(key: String, value: Int) {
        setIntNative(key, value)
    }
}


@Suppress("KotlinAmbiguousActuals")
internal expect fun getStringNative(key: String): String?

@Suppress("KotlinAmbiguousActuals")
internal expect fun setStringNative(key: String, value: String)

internal expect fun getIntNative(key: String): Int?

internal expect fun setIntNative(key: String, value: Int)