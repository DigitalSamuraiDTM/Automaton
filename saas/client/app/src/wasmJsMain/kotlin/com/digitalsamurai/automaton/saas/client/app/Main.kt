package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.digitalsamurai.automaton.saas.client.app.di.diInit
import kotlinx.browser.document
import kotlinx.browser.window

/**
 * Запускает web-приложение на весь доступный viewport браузера.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    diInit()
    ComposeViewport(document.body!!) {
        App(initialDeepLink = window.location.href)
    }
}
