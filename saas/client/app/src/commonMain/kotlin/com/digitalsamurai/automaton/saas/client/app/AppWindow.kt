package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.Navigation
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import com.digitalsamurai.automaton.saas.client.screens.networkrequests.NetworkRequestsScreen
import com.digitalsamurai.automaton.saas.client.screens.testcases.TestCasesScreen
import com.digitalsamurai.gravityui.GravityActionBar
import com.digitalsamurai.gravityui.GravityAsideHeader
import com.digitalsamurai.gravityui.NotGravityUiStandardDesign
import com.digitalsamurai.gravityui.theme.GravityTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Голова всего UI в приложении
 * Отображает AsideHeader, AppBar и навигационный контент текущего сервиса.
 *
 * @param appNavigator навигатор приложения.
 */
@OptIn(NotGravityUiStandardDesign::class)
@Composable
internal fun AppWindow(
    appNavigator: AppNavigator,
) {
    val brand = currentContentBrand(appNavigator)
    val viewModel = koinViewModel<AppViewModel>()
    val state by viewModel.state.collectAsState()
    val brandedAsideHeaderState = state.asideHeaderState.copy(
        topSection = state.asideHeaderState.topSection.copy(serviceIcon = brand.logo()),
    )
    var actionBarContent by remember {
        mutableStateOf<@Composable (modifier: Modifier) -> Unit>({})
    }

    LaunchedEffect(appNavigator, viewModel) {
        appNavigator.observeBreadcrumbNames().collect(viewModel::onBreadcrumbsChanged)
    }
    LaunchedEffect(appNavigator, viewModel) {
        viewModel.events.collect { event ->
            handleAppEvent(appNavigator, event)
        }
    }

    Row(modifier = Modifier.fillMaxSize().background(GravityTheme.colors.background)) {
        GravityAsideHeader(
            modifier = Modifier.fillMaxHeight(),
            state = brandedAsideHeaderState,
            onItemSelected = viewModel::onAsideHeaderItemSelected,
            onCollapseButtonClicked = viewModel::onAsideHeaderCollapsedButtonClicked,
        )
        Column(modifier = Modifier.fillMaxSize().weight(1f)) {
            GravityActionBar(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                state = GravityActionBar.State(
                    rootDrawableRes = state.asideHeaderState.selectedItem?.icon ?: GravityTheme.icons.house(),
                    breadcrumbState = state.breadcrumbState,
                ),
                actions = viewModel,
                topEndContent = { modifier -> actionBarContent(modifier) },
            )
            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                Navigation(
                    modifier = Modifier.fillMaxSize(),
                    appNavigator = appNavigator,
                    actionBar = { content ->
                        actionBarContent = content
                    },
                )
            }
        }
    }
}


/**
 * Выполняет навигационное действие, запрошенное AppViewModel.
 *
 * @param appNavigator навигатор приложения.
 * @param event событие каркаса приложения.
 */
internal fun handleAppEvent(appNavigator: AppNavigator, event: AppEvent) {
    when (event) {
        AppEvent.OpenHome -> appNavigator.openAsNewRoot(HomeScreen)
        AppEvent.OpenNetworkRequests -> appNavigator.open(NetworkRequestsScreen)
        AppEvent.OpenTestCases -> appNavigator.open(TestCasesScreen)
        is AppEvent.CloseScreen -> {
            appNavigator.registry.screenByName(event.screenName)?.let(appNavigator::close)
        }
    }
}
