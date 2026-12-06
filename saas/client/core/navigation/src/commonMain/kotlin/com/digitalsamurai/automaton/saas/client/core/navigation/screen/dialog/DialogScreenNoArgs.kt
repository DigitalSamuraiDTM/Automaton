package com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.navigation3.scene.DialogSceneStrategy
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenEvents
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenState
import kotlinx.serialization.KSerializer

public abstract class DialogScreenNoArgs<
    ARGS : ScreenArgs,
    STATE : ScreenState,
    EVENTS : ScreenEvents,
    ACTIONS : DialogScreenActions,
    RESULT : ScreenResult,
    >(
    argsType: kotlin.reflect.KClass<ARGS>,
    argsSerializer: KSerializer<ARGS>,
    noArgs: ARGS,
) : ScreenNoArgs<ARGS, STATE, EVENTS, ACTIONS, RESULT>(argsType, argsSerializer, noArgs) {

    override val navEntryMetadata: Map<String, Any> = DialogSceneStrategy.dialog()

    @Composable
    override fun NavToScreen(
        args: ARGS,
        appNavigator: AppNavigator,
        actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
    ) {
        val viewModel = makeViewModel()

        LaunchedEffect(Unit) {
            viewModel.events.collect { event ->
                events(event, viewModel.getActions(), appNavigator)
            }
        }

        val state = viewModel.state.collectAsState().value
        Screen(state, viewModel.getActions())
    }
}
