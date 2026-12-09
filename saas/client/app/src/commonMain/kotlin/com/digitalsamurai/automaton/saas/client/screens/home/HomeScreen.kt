package com.digitalsamurai.automaton.saas.client.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.gravityui.theme.GravityTheme
import com.digitalsamurai.gravityui.theme.typography.GravityTypography
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

internal object HomeScreen : BaseRootScreen<HomeScreen.Args, HomeScreenState, HomeScreenEvents, HomeScreenActions>(
    argsType = Args::class,
    argsSerializer = Args.serializer(),
    noArgs = Args,
) {

    @Serializable
    internal data object Args : ScreenArgs()

    override val screenName: String = "home"
    override suspend fun breadcrumbName(): String {
        return "Главная"
    }

    /**
     * Создаёт или возвращает ViewModel текущего navigation destination.
     *
     * @return ViewModel главного экрана.
     */
    @Composable
    override fun makeViewModel(): HomeScreenViewModel {
        return koinViewModel<HomeScreenViewModel>()
    }

    /**
     * Обрабатывает одноразовые события главного экрана.
     *
     * @param event событие главного экрана.
     * @param actions доступные действия экрана.
     * @param appNavigator навигатор приложения.
     */
    override suspend fun events(
        event: HomeScreenEvents,
        actions: HomeScreenActions,
        appNavigator: AppNavigator,
    ) = Unit

    /**
     * Определяет содержимое главного экрана. UI будет добавлен отдельно.
     *
     * @param state состояние главного экрана.
     * @param actions доступные действия экрана.
     */
    @Composable
    override fun Screen(state: HomeScreenState, actions: HomeScreenActions) {
        Box(
            modifier = Modifier.fillMaxSize().background(GravityTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("Hello World", style = GravityTypography.Text.b1())
        }
    }
}
