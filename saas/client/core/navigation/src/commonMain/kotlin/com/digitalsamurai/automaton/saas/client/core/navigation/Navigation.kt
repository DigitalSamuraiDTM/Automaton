package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.savedstate.read
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ARG_KEY
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenWithArgs

@Composable
public fun Navigation(
    modifier: Modifier,
    appNavigator: AppNavigator,
    startScreen: BaseRootScreen<*, *, *, *>,
    actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
) {
    NavHost(
        modifier = modifier,
        navController = appNavigator.navHostController,
        startDestination = startScreen.noArgsNavigationRoute,
        enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
        exitTransition = { fadeOut(animationSpec = tween(durationMillis = 300)) },
    ) {
        appNavigator.registry.screens.forEach { screen ->
            when (screen) {
                is DialogScreenNoArgs<*, *, *, *, *> -> dialog(route = screen.screenRoute) {
                    screen.NavToScreen(appNavigator, actionBar)
                }

                is DialogScreenWithArgs<*, *, *, *, *> -> dialog(route = screen.screenRoute) { backStackEntry ->
                    screen.navToScreen(backStackEntry, appNavigator, actionBar)
                }

                is ScreenWithArgs<*, *, *, *, *> -> composable(route = screen.screenRoute) { backStackEntry ->
                    screen.navToScreen(backStackEntry, appNavigator, actionBar)
                }

                is ScreenNoArgs<*, *, *, *, *> -> composable(route = screen.screenRoute) {
                    screen.NavToScreen(appNavigator, actionBar)
                }
            }
        }
    }
}

@Composable
private fun <ARGS : ScreenArgs> ScreenWithArgs<ARGS, *, *, *, *>.navToScreen(
    backStackEntry: NavBackStackEntry,
    appNavigator: AppNavigator,
    actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
) {
    NavToScreen(extractArgs(backStackEntry), appNavigator, actionBar)
}

private fun <ARGS : ScreenArgs> ScreenWithArgs<ARGS, *, *, *, *>.extractArgs(
    backStackEntry: NavBackStackEntry,
): ARGS {
    val encodedArgs = backStackEntry.arguments
        ?.read { getString(ARG_KEY) }
        ?: throw IllegalStateException("No args provided")
    return decodeArgs(encodedArgs)
}
