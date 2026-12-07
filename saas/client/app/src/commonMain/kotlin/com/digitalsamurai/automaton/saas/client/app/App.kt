package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.savedstate.serialization.SavedStateConfiguration
import com.digitalsamurai.automaton.saas.client.core.navigation.*
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import org.koin.mp.KoinPlatform

private val screenRegistry = ScreenRegistry(HomeScreen)
private val savedStateConfiguration = SavedStateConfiguration {
    serializersModule = screenRegistry.serializersModule
}

/**
 * Отображает навигационный каркас приложения Automaton SaaS.
 *
 * @param initialDeepLink URL, из которого восстанавливается начальный back stack, или null для обычного запуска.
 */
@Composable
internal fun App(initialDeepLink: String?) {
    MaterialTheme {
        val initialArgs = remember(initialDeepLink) {
            if (initialDeepLink == null) {
                listOf(HomeScreen.Args)
            } else {
                runCatching { screenRegistry.decodeDeepLink(initialDeepLink) }
                    .getOrElse {
                        // TODO Открыть fallback-страницу при ошибке парсинга deep link. Сейчас используется Home.
                        listOf(HomeScreen.Args)
                    }.ifEmpty {
                        // Если были открыты с диплинком без path segments, то по умолчанию открываем главную страницу
                        listOf(HomeScreen.Args)
                    }
            }
        }
        val backStack = rememberScreenBackStack(savedStateConfiguration, *initialArgs.toTypedArray())
        val globalResultProvider = remember {
            KoinPlatform.getKoin().get<GlobalResultProvider>()
        }
        val appNavigator = remember(backStack, globalResultProvider) {
            AppNavigator(
                backStack = backStack,
                registry = screenRegistry,
                globalResultProvider = globalResultProvider,
                deepLinkScheme = "app",
                deepLinkAuthority = "automaton",
            )
        }

        Navigation(
            modifier = Modifier.fillMaxSize(),
            appNavigator = appNavigator,
            actionBar = {},
        )
    }
}
