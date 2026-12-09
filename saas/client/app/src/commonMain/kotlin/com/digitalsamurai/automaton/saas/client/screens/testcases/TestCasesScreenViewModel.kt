package com.digitalsamurai.automaton.saas.client.screens.testcases

import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelNoArgs

internal class TestCasesScreenViewModel(
    loggerFactory: LoggerFactory,
) : ViewModelNoArgs<TestCasesScreenState, TestCasesScreenEvents, TestCasesScreenActions>(
    loggerFactory = loggerFactory,
    name = "TestCasesScreenViewModel",
),
    TestCasesScreenActions {

    /** @return начальное состояние экрана тестовых сценариев. */
    override fun initialState(): TestCasesScreenState = TestCasesScreenState()
}
