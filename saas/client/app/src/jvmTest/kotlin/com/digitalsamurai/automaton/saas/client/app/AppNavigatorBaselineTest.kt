package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import automaton.saas.client.app.generated.resources.Res
import automaton.saas.client.app.generated.resources.home
import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.core.navigation.Navigation
import com.digitalsamurai.automaton.saas.client.core.navigation.ScreenRegistry
import com.digitalsamurai.automaton.saas.client.core.navigation.rememberScreenBackStack
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenActions
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenEvents
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenState
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelWithArgs
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.StringResource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@OptIn(ExperimentalTestApi::class)
internal class AppNavigatorBaselineTest {

    @BeforeEach
    fun clearViewModelRegistry() {
        ViewModelRegistry.created.clear()
        ViewModelRegistry.instances.clear()
    }

    @Test
    @DisplayName("Экран кодирует и восстанавливает собственные ARGS без отдельного route-объекта")
    fun screenArgsRoundTrip() {
        val args = ArgumentsScreen.Args("request/42")

        // Проверяем round-trip аргументов и строковую идентичность экрана
        assertEquals(args, ArgumentsScreen.decodeArgs(ArgumentsScreen.encodeArgs(args)))
        assertEquals(StartArgs, StartScreen.decodeArgs(StartScreen.encodeArgs(StartArgs)))
        assertEquals("start", StartScreen.getNavigationRoute(StartArgs))
        assertEquals("arguments", ArgumentsScreen.screenName)
    }

    @Test
    @DisplayName("Registry связывает экран с именем, ARGS, metadata и polymorphic serializer")
    fun screenRegistryBaseline() {
        val args = ArgumentsScreen.Args("42")

        // Проверяем все направления lookup и метаданные экранов
        assertSame(StartScreen, testRegistry.screenByName("start"))
        assertSame(PlainScreen, testRegistry.screenByRoute("plain"))
        assertSame(ArgumentsScreen, testRegistry.screenByArgs(args))
        assertSame(ArgumentsScreen, testRegistry.screenByArgsType(ArgumentsScreen.Args::class))
        assertNull(testRegistry.screenByName("unknown"))
        assertTrue(testRegistry.isRoot(StartScreen))
        assertFalse(testRegistry.isRoot(PlainScreen))
        assertFalse(testRegistry.isDialog(ArgumentsScreen))
        assertEquals(StartScreen.breadcrumbName, testRegistry.breadcrumbName(StartScreen))

        // Проверяем сериализацию ARGS через модуль, собранный registry
        val json = Json { serializersModule = testRegistry.serializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)
        val encoded = json.encodeToString(serializer, args)
        assertEquals(args, json.decodeFromString(serializer, encoded))
    }

    @Test
    @DisplayName("Open и deep link restore используют один typed back stack и общий path codec")
    fun unifiedOpenAndRestoreFlow() = runComposeUiTest {
        val navigator = installNavigator()

        // Открываем экран обычным API и получаем path текущего состояния
        runOnIdle { navigator.open(ArgumentsScreen, ArgumentsScreen.Args("42")) }
        lateinit var path: String
        runOnIdle {
            path = navigator.currentPath()
            assertEquals(
                listOf(StartArgs, ArgumentsScreen.Args("42")),
                testRegistry.decodeBackStack(path),
            )
        }

        // Меняем корень и восстанавливаем исходную цепочку через тот же navigator
        runOnIdle { navigator.openAsNewRoot(ReplacementRootScreen) }
        runOnIdle { navigator.restore(path) }
        runOnIdle {
            assertRoutes(navigator, StartScreen, ArgumentsScreen)
            assertEquals(listOf(StartArgs, ArgumentsScreen.Args("42")), navigator.backStack.toList())
        }

        // Проверяем, что ошибка разбора не изменяет текущий back stack частично
        runOnIdle {
            val beforeFailure = navigator.backStack.toList()
            val failure = runCatching { navigator.restore("unknown") }.exceptionOrNull()
            assertTrue(failure is IllegalArgumentException)
            assertEquals(beforeFailure, navigator.backStack.toList())
        }
    }

    @Test
    @DisplayName("Навигация сохраняет порядок экранов, аргументы, возврат назад и замену корня")
    fun backStackBaseline() = runComposeUiTest {
        val navigator = installNavigator()

        // Проверяем начальный экран и последовательное открытие экранов
        runOnIdle { assertRoutes(navigator, StartScreen) }
        runOnIdle { navigator.open(PlainScreen) }
        runOnIdle { assertRoutes(navigator, StartScreen, PlainScreen) }
        runOnIdle { navigator.open(ArgumentsScreen, ArgumentsScreen.Args("first")) }
        runOnIdle { navigator.open(ArgumentsScreen, ArgumentsScreen.Args("second")) }
        runOnIdle {
            assertRoutes(navigator, StartScreen, PlainScreen, ArgumentsScreen, ArgumentsScreen)
            assertEquals(listOf("args:first", "args:second"), ViewModelRegistry.created.filter { it.startsWith("args:") })
        }

        // Возвращаемся к выбранному экрану и заменяем весь стек новым корнем
        runOnIdle { navigator.close(PlainScreen) }
        runOnIdle { assertRoutes(navigator, StartScreen, PlainScreen) }
        runOnIdle { navigator.openAsNewRoot(ReplacementRootScreen) }
        runOnIdle { assertRoutes(navigator, ReplacementRootScreen) }

        // Фиксируем текущее поведение: Back на корневом экране очищает стек
        runOnIdle { navigator.close() }
        runOnIdle { assertRoutes(navigator) }
    }

    @Test
    @DisplayName("ViewModel переиспользуется при рекомпозиции и очищается при удалении destination")
    fun viewModelLifecycleBaseline() = runComposeUiTest {
        val recomposition = mutableStateOf(0)
        val navigator = installNavigator(recomposition)

        // Открываем экран и запускаем рекомпозицию без смены destination
        runOnIdle { navigator.open(PlainScreen) }
        lateinit var plainViewModel: TrackedViewModel
        runOnIdle {
            plainViewModel = ViewModelRegistry.instances.getValue("plain")
            assertFalse(plainViewModel.isCleared)
        }
        runOnIdle { recomposition.value++ }
        runOnIdle {
            assertSame(plainViewModel, ViewModelRegistry.instances.getValue("plain"))
            assertEquals(1, ViewModelRegistry.created.count { it == "plain" })
        }

        // Открываем один тип экрана с разными аргументами и удаляем верхний destination
        runOnIdle { navigator.open(ArgumentsScreen, ArgumentsScreen.Args("first")) }
        runOnIdle { navigator.open(ArgumentsScreen, ArgumentsScreen.Args("second")) }
        lateinit var secondViewModel: TrackedViewModel
        runOnIdle {
            secondViewModel = ViewModelRegistry.instances.getValue("args:second")
            assertFalse(ViewModelRegistry.instances.getValue("args:first").isCleared)
        }
        runOnIdle { navigator.close() }
        waitUntil(timeoutMillis = 5_000) { secondViewModel.isCleared }
        runOnIdle {
            assertFalse(ViewModelRegistry.instances.getValue("args:first").isCleared)
            assertFalse(plainViewModel.isCleared)
        }

        // Заменяем корень и проверяем очистку оставшихся ViewModel
        runOnIdle { navigator.openAsNewRoot(ReplacementRootScreen) }
        waitUntil(timeoutMillis = 5_000) {
            plainViewModel.isCleared && ViewModelRegistry.instances.getValue("args:first").isCleared
        }
        runOnIdle {
            assertFalse(ViewModelRegistry.instances.getValue("replacement").isCleared)
        }
    }

    private fun ComposeUiTest.installNavigator(recomposition: State<Int>? = null): AppNavigator {
        lateinit var navigator: AppNavigator
        setContent {
            recomposition?.value
            val backStack = rememberScreenBackStack(testSavedStateConfiguration, StartArgs)
            val globalResultProvider = remember { GlobalResultProvider() }
            navigator = remember(backStack, globalResultProvider) {
                AppNavigator(
                    backStack = backStack,
                    registry = testRegistry,
                    globalResultProvider = globalResultProvider,
                )
            }
            Navigation(
                modifier = Modifier,
                appNavigator = navigator,
                actionBar = {},
            )
        }
        return navigator
    }

    private fun assertRoutes(navigator: AppNavigator, vararg expected: BaseScreen<*, *, *, *, *>) {
        assertEquals(
            expected.map { it.screenRoute },
            navigator.backStack.map { args -> testRegistry.screenByArgs(args)?.screenRoute },
        )
    }
}

private class TestState : ScreenState()
private abstract class TestEvents : ScreenEvents()
private interface TestActions : ScreenActions

private interface TrackedViewModel {
    val isCleared: Boolean
}

private object ViewModelRegistry {
    val created = mutableListOf<String>()
    val instances = mutableMapOf<String, TrackedViewModel>()
}

private class TrackingViewModel(
    owner: String,
) : ViewModelNoArgs<TestState, TestEvents, TestActions>(LoggerFactory(), owner), TestActions, TrackedViewModel {

    override var isCleared: Boolean = false
        private set

    init {
        ViewModelRegistry.created += owner
        ViewModelRegistry.instances[owner] = this
    }

    override fun initialState(): TestState = TestState()

    override fun onCleared() {
        isCleared = true
        super.onCleared()
    }
}

private class TrackingArgsViewModel(
    args: ArgumentsScreen.Args,
) : ViewModelWithArgs<ArgumentsScreen.Args, TestState, TestEvents, TestActions>(
    loggerFactory = LoggerFactory(),
    name = "args:${args.value}",
    args = args,
), TestActions, TrackedViewModel {

    override var isCleared: Boolean = false
        private set

    private val owner = "args:${args.value}"

    init {
        ViewModelRegistry.created += owner
        ViewModelRegistry.instances[owner] = this
    }

    override fun initialState(): TestState = TestState()

    override fun onCleared() {
        isCleared = true
        super.onCleared()
    }
}

@Serializable
private data object StartArgs : ScreenArgs()

private object StartScreen : BaseRootScreen<StartArgs, TestState, TestEvents, TestActions>(
    StartArgs::class,
    StartArgs.serializer(),
    StartArgs,
) {
    override val screenName = "start"
    override val breadcrumbName: StringResource = Res.string.home

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("start") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

@Serializable
private data object PlainArgs : ScreenArgs()

private object PlainScreen : ScreenNoArgs<PlainArgs, TestState, TestEvents, TestActions, Nothing>(
    PlainArgs::class,
    PlainArgs.serializer(),
    PlainArgs,
) {
    override val screenName = "plain"
    override val breadcrumbName: StringResource = Res.string.home

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("plain") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

private object ArgumentsScreen : ScreenWithArgs<ArgumentsScreen.Args, TestState, TestEvents, TestActions, Nothing>(
    Args::class,
    Args.serializer(),
) {
    @Serializable
    data class Args(val value: String) : ScreenArgs()

    override val screenName = "arguments"
    override val breadcrumbName: StringResource = Res.string.home

    @Composable
    override fun makeViewModelWithArgs(args: Args): TrackingArgsViewModel {
        return viewModel { TrackingArgsViewModel(args) }
    }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

@Serializable
private data object ReplacementArgs : ScreenArgs()

private object ReplacementRootScreen : BaseRootScreen<ReplacementArgs, TestState, TestEvents, TestActions>(
    ReplacementArgs::class,
    ReplacementArgs.serializer(),
    ReplacementArgs,
) {
    override val screenName = "replacement"
    override val breadcrumbName: StringResource = Res.string.home

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("replacement") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

private val testScreens: Set<BaseScreen<*, *, *, *, *>> = setOf(
    StartScreen,
    PlainScreen,
    ArgumentsScreen,
    ReplacementRootScreen,
)

private val testRegistry = ScreenRegistry(testScreens)
private val testSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = testRegistry.serializersModule
}
