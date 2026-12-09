package com.digitalsamurai.automaton.saas.client.screens.testcases

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenBrand
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.gravityui.theme.GravityTheme
import com.digitalsamurai.gravityui.theme.typography.GravityTypography
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

internal object TestCasesScreen : ScreenNoArgs<
    TestCasesScreen.Args,
    TestCasesScreenState,
    TestCasesScreenEvents,
    TestCasesScreenActions,
    Nothing,
    >(
    argsType = Args::class,
    argsSerializer = Args.serializer(),
    noArgs = Args,
) {

    @Serializable
    internal data object Args : ScreenArgs()

    override val screenName: String = "testCases"
    override val brand: ScreenBrand = ScreenBrand.CREATOR

    override suspend fun breadcrumbName(): String = "Тестовые сценарии"

    /** @return ViewModel тестовых сценариев в scope текущего destination. */
    @Composable
    override fun makeViewModel(): TestCasesScreenViewModel {
        return koinViewModel<TestCasesScreenViewModel>()
    }

    /**
     * Обрабатывает одноразовые события экрана.
     *
     * @param event событие экрана.
     * @param actions доступные действия экрана.
     * @param appNavigator навигатор приложения.
     */
    override suspend fun events(
        event: TestCasesScreenEvents,
        actions: TestCasesScreenActions,
        appNavigator: AppNavigator,
    ) = Unit

    /**
     * Отображает заглушку экрана тестовых сценариев.
     *
     * @param state состояние экрана.
     * @param actions доступные действия экрана.
     */
    @Composable
    override fun Screen(state: TestCasesScreenState, actions: TestCasesScreenActions) {
        Box(
            modifier = Modifier.fillMaxSize().background(GravityTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("Test Cases", style = GravityTypography.Text.b1())
        }
    }
}
