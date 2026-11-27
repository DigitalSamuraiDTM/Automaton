package com.digitalsamurai.automaton.saas.client.core.navigation.screen

public abstract class BaseRootScreen<STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions> :
    ScreenNoArgs<STATE, EVENTS, ACTIONS, Nothing>()
