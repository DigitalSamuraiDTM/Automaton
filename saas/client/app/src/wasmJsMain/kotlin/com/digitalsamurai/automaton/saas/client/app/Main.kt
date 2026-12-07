package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.window.ComposeViewport
import com.digitalsamurai.automaton.saas.client.app.di.diInit
import kotlinx.browser.window

/**
 * Запускает web-приложение на весь доступный viewport браузера.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    diInit()
    ComposeViewport(APP_CONTAINER_ID) {
        WebApp()
    }
}

/** Отображает приложение и скрывает HTML loader после первой отрисовки содержимого. */
@Composable
private fun WebApp() {
    val readySignal = remember { AppReadySignal(::appReady) }
    Box(
        modifier = Modifier.fillMaxSize().drawWithContent {
            drawContent()
            readySignal.onDraw(size)
        },
    ) {
        App(initialDeepLink = window.location.href)
    }
}

private class AppReadySignal(
    private val onReady: () -> Unit,
) {
    private var isSent = false

    /** @param size размер области, для которой выполнена отрисовка содержимого. */
    fun onDraw(size: Size) {
        if (!isSent && size.width > 0f && size.height > 0f) {
            isSent = true
            onReady()
        }
    }
}

/** Скрывает HTML loader и показывает Web-приложение. */
private external fun appReady(): Unit

private const val APP_CONTAINER_ID = "app"
