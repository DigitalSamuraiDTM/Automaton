package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitalsamurai.automaton.saas.client.core.logging.Logger
import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

public abstract class ScreenNoArgs<
    ARGS : ScreenArgs,
    STATE : ScreenState,
    EVENTS : ScreenEvents,
    ACTIONS : ScreenActions,
    RESULT : ScreenResult,
    >(
    override val argsType: KClass<ARGS>,
    override val argsSerializer: KSerializer<ARGS>,
    public val noArgs: ARGS,
) : BaseScreen<ARGS, STATE, EVENTS, ACTIONS, RESULT>(), BreadcrumbsScreen {

    public val noArgsNavigationRoute: String get() = getNavigationRoute(noArgs)

    final override fun getNavigationRoute(args: ARGS): String = screenName

    @Composable
    public abstract fun makeViewModel(): ViewModelNoArgs<STATE, EVENTS, ACTIONS>

    @Composable
    public open fun ActionBarContent(state: STATE, actions: ACTIONS, modifier: Modifier): Unit = Unit

    /** Отображает экран, используя принадлежащий ему пустой экземпляр аргументов. */
    @Composable
    public open fun NavToScreen(
        appNavigator: AppNavigator,
        actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
    ) {
        NavToScreen(noArgs, appNavigator, actionBar)
    }

    @Composable
    override fun NavToScreen(
        args: ARGS,
        appNavigator: AppNavigator,
        actionBar: @Composable (@Composable (modifier: Modifier) -> Unit) -> Unit,
    ) {
        val viewModel = makeViewModel()

        val state = viewModel.state.collectAsState().value

        LaunchedEffect(Unit) {
            viewModel.events.collect {
                events(it, viewModel.getActions(), appNavigator)
            }
        }

        actionBar { modifier ->
            ActionBarContent(state, viewModel.getActions(), modifier)
        }

        Screen(state, viewModel.getActions())
    }
}

public abstract class ViewModelNoArgs<STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions>(
    loggerFactory: LoggerFactory,
    private val name: String = "BaseViewModel",
) : ViewModel() {

    protected val logger: Logger = loggerFactory.build(name)

    public abstract fun initialState(): STATE

    @Suppress("UNCHECKED_CAST")
    public open fun getActions(): ACTIONS = this as ACTIONS

    private val _state = MutableStateFlow<STATE>(initialState())
    public val state: StateFlow<STATE> = _state

    private var _events = MutableSharedFlow<EVENTS>(extraBufferCapacity = 1)
    public val events: SharedFlow<EVENTS> = _events

    protected fun updateState(update: STATE.() -> STATE) {
        _state.update { state ->
            update(state)
        }
    }

    protected fun event(event: EVENTS) {
        viewModelScope.launch(Dispatchers.Default) {
            _events.emit(event)
        }
    }
}

public abstract class ScreenState

public abstract class ScreenEvents

public interface ScreenActions
