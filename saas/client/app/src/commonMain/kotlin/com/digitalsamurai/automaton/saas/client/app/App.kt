package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.core.navigation.Navigation
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import org.koin.mp.KoinPlatform

private val screens: Set<BaseScreen<*, *, *, *, *>> = setOf(HomeScreen)

/**
 * Отображает навигационный каркас приложения Automaton SaaS.
 */
@Composable
internal fun App() {
    MaterialTheme {
        val navHostController = rememberNavController()
        val globalResultProvider = remember {
            KoinPlatform.getKoin().get<GlobalResultProvider>()
        }
        val appNavigator = remember(navHostController, globalResultProvider) {
            AppNavigator(
                navHostController = navHostController,
                screens = screens,
                globalResultProvider = globalResultProvider,
            )
        }

        Navigation(
            modifier = Modifier.fillMaxSize(),
            appNavigator = appNavigator,
            startScreen = HomeScreen,
            actionBar = {},
        )
    }
}
