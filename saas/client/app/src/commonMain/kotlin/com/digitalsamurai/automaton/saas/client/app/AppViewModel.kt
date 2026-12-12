package com.digitalsamurai.automaton.saas.client.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.digitalsamurai.gravityui.GravityActionBar
import com.digitalsamurai.gravityui.GravityAsideHeader
import com.digitalsamurai.gravityui.GravityBreadcrumbs
import com.digitalsamurai.gravityui.theme.GravityTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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

internal sealed interface AppEvent {
    data object OpenHome : AppEvent
    data object OpenNetworkRequests : AppEvent
    data object OpenTestCases : AppEvent
    data class CloseScreen(val screenName: String) : AppEvent
}

/** Управляет состоянием каркаса и сообщает UI о необходимых навигационных действиях. */
internal class AppViewModel : ViewModel(), GravityActionBar.Actions {

    private val _state = MutableStateFlow(initialState())
    internal val state: StateFlow<AppState> = _state

    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 1)
    internal val events: SharedFlow<AppEvent> = _events

    /**
     * Обновляет выбранный пункт и запрашивает открытие соответствующего сервиса.
     *
     * @param item выбранный пункт AsideHeader.
     */
    internal fun onAsideHeaderItemSelected(item: GravityAsideHeader.State.Item<AsideHeaderItem>) {
        if (item.id == state.value.asideHeaderState.selectedItem?.id) return
        _state.update { state ->
            state.copy(asideHeaderState = state.asideHeaderState.copy(selectedItem = item))
        }
        val event = when (item.id) {
            AsideHeaderItem.HOME -> AppEvent.OpenHome
            AsideHeaderItem.NETWORK_REQUESTS -> AppEvent.OpenNetworkRequests
            AsideHeaderItem.TEST_CASES -> AppEvent.OpenTestCases
        }
        emit(event)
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
     * Обновляет breadcrumbs, полученные от навигационного back stack.
     *
     * @param breadcrumbs пары стабильного имени экрана и отображаемого текста.
     */
    internal fun onBreadcrumbsChanged(breadcrumbs: List<Pair<String, String>>) {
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

    /**
     * Запрашивает закрытие destinations выше выбранного breadcrumb.
     *
     * @param item выбранный breadcrumb.
     */
    override fun onItemClick(item: GravityBreadcrumbs.State.Item) {
        emit(AppEvent.CloseScreen(item.id))
    }

    private fun emit(event: AppEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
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
