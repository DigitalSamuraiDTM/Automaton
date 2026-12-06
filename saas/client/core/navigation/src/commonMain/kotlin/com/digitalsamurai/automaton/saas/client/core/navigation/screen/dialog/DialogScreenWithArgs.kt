package com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.navigation3.scene.DialogSceneStrategy
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenEvents
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenState
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import kotlinx.serialization.KSerializer

public abstract class DialogScreenWithArgs<ARGS : ScreenArgs, STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : DialogScreenActions, RESULT : ScreenResult>(
    override val argsType: kotlin.reflect.KClass<ARGS>,
    override val argsSerializer: KSerializer<ARGS>,
) : ScreenWithArgs<ARGS, STATE, EVENTS, ACTIONS, RESULT>(argsType, argsSerializer) {

    override val navEntryMetadata: Map<String, Any> = DialogSceneStrategy.dialog()

    @Composable
    override fun NavToScreen(
        args: ARGS,
        appNavigator: AppNavigator,
        actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
    ) {
        val viewModel = makeViewModelWithArgs(args)

        LaunchedEffect(Unit) {
            viewModel.events.collect { event ->
                events(event, viewModel.getActions(), appNavigator)
            }
        }

        val state = viewModel.state.collectAsState().value
        Screen(state, viewModel.getActions())
    }
}
