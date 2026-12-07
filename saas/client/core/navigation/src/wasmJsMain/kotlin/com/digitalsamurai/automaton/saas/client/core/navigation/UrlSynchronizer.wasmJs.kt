package com.digitalsamurai.automaton.saas.client.core.navigation

import kotlinx.browser.window

@OptIn(ExperimentalWasmJsInterop::class)
actual fun updateUrl(path: String) {
    val url = if (path.isBlank()) "/" else "/$path"
    window.history.replaceState(null, "", url)
}
