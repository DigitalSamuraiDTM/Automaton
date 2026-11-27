package com.digitalsamurai.automaton.saas.client.app.di

import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreenViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

internal val diMainModule = module {
    single { LoggerFactory() }
    single { GlobalResultProvider() }
    viewModel { HomeScreenViewModel(loggerFactory = get()) }
}
