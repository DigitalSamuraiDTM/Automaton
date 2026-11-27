package com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenEvents
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenState

public abstract class DialogScreenNoArgs<STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : DialogScreenActions, RESULT : ScreenResult> :
    ScreenNoArgs<STATE, EVENTS, ACTIONS, RESULT>() {

    @Composable
    override fun NavToScreen(
        appNavigator: AppNavigator,
        actionBar: @Composable ((@Composable ((Modifier) -> Unit)) -> Unit),
    ) {
        val viewModel = makeViewModel()

        LaunchedEffect(Unit) {
            viewModel.events.collect { event ->
                events(event, viewModel.getActions(), appNavigator)
            }
        }

        val state = viewModel.state.collectAsState().value
        Dialog(onDismissRequest = viewModel.getActions()::onDismiss) {
            Screen(state, viewModel.getActions())
        }
    }
}