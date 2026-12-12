package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation3.runtime.NavBackStack
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.core.navigation.ScreenRegistry
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenBrand
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import com.digitalsamurai.automaton.saas.client.screens.networkrequests.NetworkRequestsScreen
import com.digitalsamurai.automaton.saas.client.screens.testcases.TestCasesScreen
import com.digitalsamurai.gravityui.GravityBreadcrumbs
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@OptIn(ExperimentalTestApi::class)
internal class AppViewModelTest {

    @Test
    @DisplayName("AppViewModel переключает сервисы, brand, breadcrumbs и состояние AsideHeader")
    fun serviceNavigationLifecycle() = runComposeUiTest {
        val navigator = AppNavigator(
            backStack = NavBackStack(HomeScreen.Args),
            registry = ScreenRegistry(HomeScreen, NetworkRequestsScreen, TestCasesScreen),
            globalResultProvider = GlobalResultProvider(),
            deepLinkScheme = "app",
            deepLinkAuthority = "automaton",
        )
        val viewModel = AppViewModel()
        setContent {
            LaunchedEffect(viewModel) {
                viewModel.events.collect { event -> handleAppEvent(navigator, event) }
            }
            LaunchedEffect(viewModel) {
                navigator.observeBreadcrumbNames().collect(viewModel::onBreadcrumbsChanged)
            }
        }

        // Открываем Grabber и проверяем destination, brand и breadcrumbs
        runOnIdle {
            viewModel.onAsideHeaderItemSelected(
                viewModel.state.value.asideHeaderState.middleSection.itemsList.first {
                    it.id == AsideHeaderItem.NETWORK_REQUESTS
                },
            )
            waitUntil { navigator.backStack.lastOrNull() == NetworkRequestsScreen.Args }
            assertEquals(NetworkRequestsScreen.Args, navigator.backStack.last())
            assertEquals(ScreenBrand.GRABBER, currentContentBrand(navigator))
        }
        waitUntil {
            viewModel.state.value.breadcrumbState.itemsList.any { it.id == "networkRequests" }
        }

        // Открываем Creator и переключаем collapsed-состояние панели
        runOnIdle {
            viewModel.onAsideHeaderItemSelected(
                viewModel.state.value.asideHeaderState.middleSection.itemsList.first {
                    it.id == AsideHeaderItem.TEST_CASES
                },
            )
            waitUntil { navigator.backStack.lastOrNull() == TestCasesScreen.Args }
            assertEquals(TestCasesScreen.Args, navigator.backStack.last())
            assertEquals(ScreenBrand.CREATOR, currentContentBrand(navigator))
            assertFalse(viewModel.state.value.asideHeaderState.isCollapsed)
            viewModel.onAsideHeaderCollapsedButtonClicked()
            assertTrue(viewModel.state.value.asideHeaderState.isCollapsed)
        }

        // Возвращаемся по breadcrumb на Home и проверяем общую палитру
        runOnIdle {
            viewModel.onItemClick(GravityBreadcrumbs.State.Item(id = "home", title = "Главная"))
            waitUntil { navigator.backStack.toList() == listOf(HomeScreen.Args) }
            assertEquals(listOf(HomeScreen.Args), navigator.backStack.toList())
            assertEquals(ScreenBrand.DEFAULT, currentContentBrand(navigator))
        }
    }
}
