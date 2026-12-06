package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

public abstract class BaseRootScreen<
    ARGS : ScreenArgs,
    STATE : ScreenState,
    EVENTS : ScreenEvents,
    ACTIONS : ScreenActions,
    >(
    argsType: KClass<ARGS>,
    argsSerializer: KSerializer<ARGS>,
    noArgs: ARGS,
) : ScreenNoArgs<ARGS, STATE, EVENTS, ACTIONS, Nothing>(argsType, argsSerializer, noArgs)
