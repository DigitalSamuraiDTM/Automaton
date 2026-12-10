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
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenBrand
import kotlinx.browser.window
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.configureWebResources
import org.jetbrains.compose.resources.preloadImageVector

/**
 * Запускает web-приложение на весь доступный viewport браузера.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // конфигурируем ресурсы веб сервера, чтобы доставались всегда от корня в /composeResources
    configureWebResources {
        resourcePathMapping { path -> "/${path.removePrefix("./")}" }
    }

    diInit()
    ComposeViewport(APP_CONTAINER_ID) {
        WebApp()
    }
}

/** Предзагружает brand-ресурсы, отображает приложение и скрывает HTML loader после его первой отрисовки. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun WebApp() {
    val readySignal = remember { AppReadySignal(::appReady) }

    // TODO это костыль. Необходимо проработать пункт 13 в TODO.md
    val brandLogosReady = ScreenBrand.entries
        .map { brand -> preloadImageVector(brand.logo()).value }
        .all { imageVector -> imageVector != null }
    Box(
        modifier = Modifier.fillMaxSize().drawWithContent {
            drawContent()
            if (brandLogosReady) readySignal.onDraw(size)
        },
    ) {
        if (brandLogosReady) {
            App(initialDeepLink = window.location.href)
        }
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
