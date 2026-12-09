package com.digitalsamurai.automaton.saas.client.screens.networkrequests

import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelNoArgs

internal class NetworkRequestsScreenViewModel(
    loggerFactory: LoggerFactory,
) : ViewModelNoArgs<NetworkRequestsScreenState, NetworkRequestsScreenEvents, NetworkRequestsScreenActions>(
    loggerFactory = loggerFactory,
    name = "NetworkRequestsScreenViewModel",
),
    NetworkRequestsScreenActions {

    /** @return начальное состояние экрана сетевых запросов. */
    override fun initialState(): NetworkRequestsScreenState = NetworkRequestsScreenState()
}
