package com.digitalsamurai.automaton.saas.client.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.screens.home.HomeScreen
import com.digitalsamurai.automaton.saas.client.screens.networkrequests.NetworkRequestsScreen
import com.digitalsamurai.automaton.saas.client.screens.testcases.TestCasesScreen
import com.digitalsamurai.gravityui.GravityActionBar
import com.digitalsamurai.gravityui.GravityAsideHeader
import com.digitalsamurai.gravityui.GravityBreadcrumbs
import com.digitalsamurai.gravityui.theme.GravityTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class AsideHeaderItem {
    HOME,
    NETWORK_REQUESTS,
    TEST_CASES,
}

internal data class AppState(
    val asideHeaderState: GravityAsideHeader.State<AsideHeaderItem>,
    val breadcrumbState: GravityBreadcrumbs.State,
)

/** Управляет состоянием AsideHeader, AppBar и навигацией между сервисами. */
internal class AppViewModel(
    private val appNavigator: AppNavigator,
) : ViewModel(), GravityActionBar.Actions {

    private val _state = MutableStateFlow(initialState())
    internal val state: StateFlow<AppState> = _state

    init {
        collectBreadcrumbs()
    }

    /** Подписывается на breadcrumbs текущего back stack и переносит их в AppState. */
    private fun collectBreadcrumbs() {
        viewModelScope.launch {
            appNavigator.observeBreadcrumbNames().collect { breadcrumbs ->
                _state.update { state ->
                    state.copy(
                        breadcrumbState = state.breadcrumbState.copy(
                            itemsList = breadcrumbs.map { (id, title) ->
                                GravityBreadcrumbs.State.Item(id = id, title = title)
                            },
                        ),
                    )
                }
            }
        }
    }

    /**
     * Обновляет выбранный пункт и открывает соответствующий сервис.
     *
     * @param item выбранный пункт AsideHeader.
     */
    internal fun onAsideHeaderItemSelected(item: GravityAsideHeader.State.Item<AsideHeaderItem>) {
        if (item.id == state.value.asideHeaderState.selectedItem?.id) return
        _state.update { state ->
            state.copy(asideHeaderState = state.asideHeaderState.copy(selectedItem = item))
        }
        when (item.id) {
            AsideHeaderItem.HOME -> appNavigator.openAsNewRoot(HomeScreen)
            AsideHeaderItem.NETWORK_REQUESTS -> appNavigator.open(NetworkRequestsScreen)
            AsideHeaderItem.TEST_CASES -> appNavigator.open(TestCasesScreen)
        }
    }

    /** Переключает collapsed-состояние AsideHeader. */
    internal fun onAsideHeaderCollapsedButtonClicked() {
        _state.update { state ->
            state.copy(
                asideHeaderState = state.asideHeaderState.copy(
                    isCollapsed = !state.asideHeaderState.isCollapsed,
                ),
            )
        }
    }

    /**
     * Закрывает destinations выше выбранного breadcrumb.
     *
     * @param item выбранный breadcrumb.
     */
    override fun onItemClick(item: GravityBreadcrumbs.State.Item) {
        appNavigator.registry.screenByName(item.id)?.let(appNavigator::close)
    }

    /** @return начальное состояние каркаса приложения. */
    private fun initialState(): AppState {
        val homeItem = GravityAsideHeader.State.Item(
            id = AsideHeaderItem.HOME,
            title = "Главная",
            icon = GravityTheme.icons.house(),
        )
        val networkRequestsItem = GravityAsideHeader.State.Item(
            id = AsideHeaderItem.NETWORK_REQUESTS,
            title = "Сетевые запросы",
            icon = GravityTheme.icons.server(),
        )
        val testCasesItem = GravityAsideHeader.State.Item(
            id = AsideHeaderItem.TEST_CASES,
            title = "Тестовые сценарии",
            icon = GravityTheme.icons.stack(),
        )
        return AppState(
            asideHeaderState = GravityAsideHeader.State(
                isCollapsed = false,
                topSection = GravityAsideHeader.State.TopSection(
                    serviceName = "AUTOMATON",
                    serviceIcon = GravityTheme.icons.house(),
                    itemsList = emptyList(),
                ),
                selectedItem = homeItem,
                middleSection = GravityAsideHeader.State.MiddleSection(
                    itemsList = listOf(homeItem, networkRequestsItem, testCasesItem),
                    extraButton = null,
                ),
                bottomSection = GravityAsideHeader.State.BottomSection(itemsList = emptyList()),
            ),
            breadcrumbState = GravityBreadcrumbs.State(
                itemsList = emptyList(),
                enableExpanding = false,
            ),
        )
    }
}
