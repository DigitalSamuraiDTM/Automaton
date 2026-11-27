package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

public abstract class ScreenWithArgs<ARGS : ScreenArgs, STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions, RESULT : ScreenResult>(
    public open val argsSerializer: KSerializer<ARGS>,
) :
    BaseScreen<STATE, EVENTS, ACTIONS, RESULT>(), BreadcrumbsScreen {

    public fun getNavigationRoute(args: ARGS): String {
        return "$route/${encodeInBase64(argsSerializer, args)}"
    }

    override val screenRoute: String get() = "$route/{$ARG_KEY}"

    @Composable
    public abstract fun makeViewModelWithArgs(args: ARGS): ViewModelWithArgs<ARGS, STATE, EVENTS, ACTIONS>

    @Composable
    public open fun ActionBarContent(state: STATE, actions: ACTIONS, modifier: Modifier): Unit = Unit

    @Composable
    public fun NavToScreen(
        appNavigator: AppNavigator,
        actionBar: @Composable ((@Composable ((modifier: Modifier) -> Unit)) -> Unit),
        args: ScreenArgs,
    ) {

        @Suppress("UNCHECKED_CAST")
        val viewModel = makeViewModelWithArgs(args as ARGS)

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

@OptIn(ExperimentalEncodingApi::class)
internal fun <T> encodeInBase64(serializer: KSerializer<T>, value: T): String {
    val encodedJsonArgs = Json.encodeToString(serializer, value)
    println("encodeJSON: $encodedJsonArgs")
    return Base64.encode(encodedJsonArgs.encodeToByteArray())
}

@OptIn(ExperimentalEncodingApi::class)
internal fun <T> String.decodeFromBase64(valueType: KSerializer<T>): T {
    val decodedBase64 = Base64.decode(this)
    val j = Json {
        ignoreUnknownKeys = true
    }
    val decodedJsonValue: T = j.decodeFromString(valueType, decodedBase64.decodeToString())
    return decodedJsonValue
}

public abstract class ScreenArgs

internal const val ARG_KEY = "arg"
