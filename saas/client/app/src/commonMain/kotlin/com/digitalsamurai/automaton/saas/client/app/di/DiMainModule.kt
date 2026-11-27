package com.digitalsamurai.automaton.saas.client.app.di

import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import org.koin.dsl.module

internal val diMainModule = module {
    single { LoggerFactory() }
    single { GlobalResultProvider() }
}
