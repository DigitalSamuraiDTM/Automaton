package com.digitalsamurai.automaton.saas.client.core.window.models

public data class WindowState(
    val height: Int,
    val width: Int,
    val type: Type
) {
    public enum class Type {
        FULL_SCREEN,
        FLOATING
    }
}