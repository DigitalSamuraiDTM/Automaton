package com.digitalsamurai.automaton.saas.client.screens.networkrequests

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

internal object NetworkRequestsScreen : ScreenNoArgs<
    NetworkRequestsScreen.Args,
    NetworkRequestsScreenState,
    NetworkRequestsScreenEvents,
    NetworkRequestsScreenActions,
    Nothing,
    >(
    argsType = Args::class,
    argsSerializer = Args.serializer(),
    noArgs = Args,
) {

    @Serializable
    internal data object Args : ScreenArgs()

    override val screenName: String = "networkRequests"
    override val brand: ScreenBrand = ScreenBrand.GRABBER

    override suspend fun breadcrumbName(): String = "Сетевые запросы"

    /** @return ViewModel экрана сетевых запросов в scope текущего destination. */
    @Composable
    override fun makeViewModel(): NetworkRequestsScreenViewModel {
        return koinViewModel<NetworkRequestsScreenViewModel>()
    }

    /**
     * Обрабатывает одноразовые события экрана.
     *
     * @param event событие экрана.
     * @param actions доступные действия экрана.
     * @param appNavigator навигатор приложения.
     */
    override suspend fun events(
        event: NetworkRequestsScreenEvents,
        actions: NetworkRequestsScreenActions,
        appNavigator: AppNavigator,
    ) = Unit

    /**
     * Отображает заглушку экрана сетевых запросов.
     *
     * @param state состояние экрана.
     * @param actions доступные действия экрана.
     */
    @Composable
    override fun Screen(state: NetworkRequestsScreenState, actions: NetworkRequestsScreenActions) {
        Box(
            modifier = Modifier.fillMaxSize().background(GravityTheme.colors.background),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("Network Requests", style = GravityTypography.Text.b1())
        }
    }
}
