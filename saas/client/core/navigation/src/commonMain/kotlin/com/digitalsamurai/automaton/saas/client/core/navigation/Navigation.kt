package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.savedstate.read
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ARG_KEY
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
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
    val navHostController = rememberNavController()

    NavHost(
        modifier = modifier,
        navController = navHostController,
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

    LaunchedEffect(navHostController, appNavigator) {
        var renderedArgs = appNavigator.backStack.take(1)
        snapshotFlow { appNavigator.backStack.toList() }.collect { targetArgs ->
            navHostController.syncBackStack(renderedArgs, targetArgs, appNavigator.registry)
            renderedArgs = targetArgs
        }
    }
}

/** Временно отражает типизированный back stack в Navigation 2 до перехода на NavDisplay. */
private fun NavHostController.syncBackStack(
    renderedArgs: List<ScreenArgs>,
    targetArgs: List<ScreenArgs>,
    registry: ScreenRegistry,
) {
    if (targetArgs.isEmpty()) {
        repeat(renderedArgs.size) { popBackStack() }
        return
    }

    val commonSize = renderedArgs.zip(targetArgs).takeWhile { (rendered, target) ->
        rendered == target
    }.size

    if (commonSize == 0) {
        navigate(registry.navigationRoute(targetArgs.first())) {
            popUpTo(0) { inclusive = true }
        }
    } else {
        repeat(renderedArgs.size - commonSize) { popBackStack() }
    }

    targetArgs.drop(commonSize.coerceAtLeast(1)).forEach { args ->
        navigate(registry.navigationRoute(args))
    }
}

private fun ScreenRegistry.navigationRoute(args: ScreenArgs): String {
    val screen = screenByArgs(args) ?: error("No screen registered for ${args::class}")
    return navigationRoute(screen, args)
}

private fun <ARGS : ScreenArgs> navigationRoute(
    screen: BaseScreen<ARGS, *, *, *, *>,
    args: ScreenArgs,
): String {
    require(screen.argsType.isInstance(args)) {
        "Arguments ${args::class} do not belong to ${screen.screenName}"
    }
    @Suppress("UNCHECKED_CAST")
    return screen.getNavigationRoute(args as ARGS)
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
