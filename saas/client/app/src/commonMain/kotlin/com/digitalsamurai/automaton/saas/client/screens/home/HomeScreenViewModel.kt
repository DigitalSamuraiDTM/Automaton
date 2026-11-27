package com.digitalsamurai.automaton.saas.client.screens.home

import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelNoArgs

internal class HomeScreenViewModel(
    loggerFactory: LoggerFactory,
) : ViewModelNoArgs<HomeScreenState, HomeScreenEvents, HomeScreenActions>(
    loggerFactory = loggerFactory,
    name = "HomeScreenViewModel",
),
    HomeScreenActions {

    /**
     * Создаёт начальное состояние главного экрана.
     *
     * @return пустое состояние главного экрана.
     */
    override fun initialState(): HomeScreenState = HomeScreenState()
}
