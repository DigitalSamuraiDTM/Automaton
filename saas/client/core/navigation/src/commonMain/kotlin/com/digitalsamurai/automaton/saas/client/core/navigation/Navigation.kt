package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs

@Composable
public fun Navigation(
    modifier: Modifier,
    appNavigator: AppNavigator,
    actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
) {
    if (appNavigator.backStack.isNotEmpty()) {
        NavDisplay(
            modifier = modifier,
            backStack = appNavigator.backStack,
            onBack = { appNavigator.close() },
            sceneStrategies = listOf(
                remember { DialogSceneStrategy() },
                remember { SinglePaneSceneStrategy() },
            ),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberResultEventBusNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = { args ->
                createNavEntry(args, appNavigator, actionBar)
            },
        )
    }

    val currentPath = appNavigator.observeCurrentPath().collectAsState(appNavigator.currentPath())
    SideEffect {
        updateUrl(currentPath.value)
    }
}

private fun createNavEntry(
    args: ScreenArgs,
    appNavigator: AppNavigator,
    actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
): NavEntry<ScreenArgs> {
    val screen = appNavigator.registry.screenByArgs(args)
        ?: error("No screen registered for ${args::class}")
    return createNavEntry(screen, args, appNavigator, actionBar)
}

private fun <ARGS : ScreenArgs> createNavEntry(
    screen: BaseScreen<ARGS, *, *, *, *>,
    args: ScreenArgs,
    appNavigator: AppNavigator,
    actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
): NavEntry<ScreenArgs> {
    require(screen.argsType.isInstance(args)) {
        "Arguments ${args::class} do not belong to ${screen.screenName}"
    }
    @Suppress("UNCHECKED_CAST")
    val typedArgs = args as ARGS
    return NavEntry(
        key = args,
        contentKey = args,
        metadata = screen.navEntryMetadata,
    ) {
        screen.NavToScreen(typedArgs, appNavigator, actionBar)
    }
}
