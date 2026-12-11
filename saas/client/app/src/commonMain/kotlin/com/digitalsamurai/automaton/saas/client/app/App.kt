package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.savedstate.serialization.SavedStateConfiguration
import com.digitalsamurai.automaton.saas.client.core.navigation.*
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenBrand
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import com.digitalsamurai.automaton.saas.client.screens.networkrequests.NetworkRequestsScreen
import com.digitalsamurai.automaton.saas.client.screens.testcases.TestCasesScreen
import com.digitalsamurai.gravityui.theme.GravityTheme
import org.koin.mp.KoinPlatform

private val screenRegistry = ScreenRegistry(HomeScreen, NetworkRequestsScreen, TestCasesScreen)
private val savedStateConfiguration = SavedStateConfiguration {
    serializersModule = screenRegistry.serializersModule
}

/**
 * Отображает навигационный каркас приложения Automaton SaaS.
 *
 * @param initialDeepLink URL, из которого восстанавливается начальный back stack, или null для обычного запуска.
 */
@Composable
fun App(initialDeepLink: String?) {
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
    LaunchedEffect(initialDeepLink) {
        appNavigator.restore(initialArgs)
    }
    val brand = currentContentBrand(appNavigator)

    GravityTheme(theme = GravityTheme.Theme.SYSTEM, brandPalette = brand.toBrandPalette()) {
        AppWindow(appNavigator = appNavigator)
    }
}

/** @return brand последнего не-dialog экрана в основном контенте или DEFAULT при пустом back stack. */
internal fun currentContentBrand(appNavigator: AppNavigator): ScreenBrand {
    appNavigator.backStack.asReversed().forEach { args ->
        val screen = appNavigator.registry.screenByArgs(args) ?: return@forEach
        if (!appNavigator.registry.isDialog(screen)) {
            return screen.brand
        }
    }
    return ScreenBrand.DEFAULT
}
