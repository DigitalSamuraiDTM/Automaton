package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

public abstract class ScreenWithArgs<
    ARGS : ScreenArgs,
    STATE : ScreenState,
    EVENTS : ScreenEvents,
    ACTIONS : ScreenActions,
    RESULT : ScreenResult,
    >(
    override val argsType: KClass<ARGS>,
    override val argsSerializer: KSerializer<ARGS>,
) : BaseScreen<ARGS, STATE, EVENTS, ACTIONS, RESULT>(), BreadcrumbsScreen {

    override val screenRoute: String get() = "$screenName/{$ARG_KEY}"

    @Composable
    public abstract fun makeViewModelWithArgs(args: ARGS): ViewModelWithArgs<ARGS, STATE, EVENTS, ACTIONS>

    @Composable
    public open fun ActionBarContent(state: STATE, actions: ACTIONS, modifier: Modifier): Unit = Unit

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
        actionBar { modifier ->
            ActionBarContent(state, viewModel.getActions(), modifier)
        }
        Screen(state, viewModel.getActions())
    }
}

public abstract class ViewModelWithArgs<ARGS : ScreenArgs, STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions>(
    loggerFactory: LoggerFactory,
    private val name: String = "ViewModelWithArgs",
    protected open val args: ARGS,
) : ViewModelNoArgs<STATE, EVENTS, ACTIONS>(loggerFactory = loggerFactory, name = name)

internal const val ARG_KEY = "arg"
