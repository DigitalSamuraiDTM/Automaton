package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import androidx.compose.runtime.Composable
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator

/**
 * Презентация базового экрана.
 */
public abstract class BaseScreen<STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions, RESULT : ScreenResult> {

    /**
     * Выражает название экрана в навигации
     */
    protected abstract val route: String

    public open val screenRoute: String get() = route

    @Composable
    public abstract fun Screen(state: STATE, actions: ACTIONS)

    public abstract suspend fun events(event: EVENTS, actions: ACTIONS, appNavigator: AppNavigator)
}
