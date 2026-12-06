package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.savedstate.serialization.SavedStateConfiguration
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.core.navigation.Navigation
import com.digitalsamurai.automaton.saas.client.core.navigation.ScreenRegistry
import com.digitalsamurai.automaton.saas.client.core.navigation.rememberScreenBackStack
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import org.koin.mp.KoinPlatform

private val screenRegistry = ScreenRegistry(HomeScreen)
private val savedStateConfiguration = SavedStateConfiguration {
    serializersModule = screenRegistry.serializersModule
}

/**
 * Отображает навигационный каркас приложения Automaton SaaS.
 */
@Composable
internal fun App() {
    MaterialTheme {
        val backStack = rememberScreenBackStack(savedStateConfiguration, HomeScreen.Args)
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
