package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import kotlinx.serialization.KSerializer

public abstract class BaseRootScreen<
    ARGS : ScreenArgs,
    STATE : ScreenState,
    EVENTS : ScreenEvents,
    ACTIONS : ScreenActions,
    >(
    argsSerializer: KSerializer<ARGS>,
    noArgs: ARGS,
) : ScreenNoArgs<ARGS, STATE, EVENTS, ACTIONS, Nothing>(argsSerializer, noArgs)
