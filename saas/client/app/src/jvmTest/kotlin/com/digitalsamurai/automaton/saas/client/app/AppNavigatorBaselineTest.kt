package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.foundation.text.BasicText
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.digitalsamurai.automaton.saas.client.core.logging.LoggerFactory
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import com.digitalsamurai.automaton.saas.client.core.navigation.GlobalResultProvider
import com.digitalsamurai.automaton.saas.client.core.navigation.Navigation
import com.digitalsamurai.automaton.saas.client.core.navigation.ScreenRegistry
import com.digitalsamurai.automaton.saas.client.core.navigation.rememberScreenBackStack
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenEvents
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenState
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ViewModelWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenActions
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenWithArgs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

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
    fun screenRegistryBaseline() = runBlocking {
        val args = ArgumentsScreen.Args("42")

        // Проверяем все направления lookup и метаданные экранов
        assertSame(StartScreen, testRegistry.screenByName("start"))
        assertSame(PlainScreen, testRegistry.screenByName("plain"))
        assertSame(ArgumentsScreen, testRegistry.screenByArgs(args))
        assertSame(ArgumentsScreen, testRegistry.screenByArgsType(ArgumentsScreen.Args::class))
        assertNull(testRegistry.screenByName("unknown"))
        assertTrue(testRegistry.isRoot(StartScreen))
        assertFalse(testRegistry.isRoot(PlainScreen))
        assertFalse(testRegistry.isDialog(ArgumentsScreen))
        assertTrue(testRegistry.isDialog(TestDialogScreen))
        assertTrue(testRegistry.isDialog(DialogArgumentsScreen))
        assertTrue(TestDialogScreen.navEntryMetadata.isNotEmpty())
        assertTrue(DialogArgumentsScreen.navEntryMetadata.isNotEmpty())
        assertEquals(StartScreen.breadcrumbName(), testRegistry.breadcrumbName(StartScreen))

        // Проверяем сериализацию ARGS через модуль, собранный registry
        val json = Json { serializersModule = testRegistry.serializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)
        val encoded = json.encodeToString(serializer, args)
        assertEquals(args, json.decodeFromString(serializer, encoded))
    }

    @Test
    @DisplayName("Registry отклоняет имена экранов, зарезервированные для API и Compose resources")
    fun reservedScreenNames() {
        listOf("api", "composeResources").forEach { reservedName ->
            // Пытаемся зарегистрировать экран с зарезервированным именем
            val failure = assertThrows<IllegalArgumentException> {
                ScreenRegistry(NamedRootScreen(reservedName))
            }

            // Проверяем сообщение с конфликтующим именем
            assertTrue(failure.message?.contains(reservedName) == true)
        }
    }

    @Test
    @DisplayName("Open и deep link restore используют один typed back stack и общий URI codec")
    fun unifiedOpenAndRestoreFlow() = runComposeUiTest {
        val navigator = installNavigator()
        val args = ArgumentsScreen.Args("request/42?# Привет")

        // Открываем экран обычным API и получаем URI текущего состояния
        runOnIdle { navigator.open(ArgumentsScreen, args) }
        lateinit var deepLink: String
        runOnIdle {
            val path = navigator.currentPath()
            deepLink = navigator.currentDeepLink()
            assertEquals(listOf(StartArgs, args), testRegistry.decodeBackStack(path))
            assertEquals(listOf(StartArgs, args), testRegistry.decodeDeepLink(deepLink))
            assertTrue(deepLink.startsWith("app://automaton/"))
        }

        // Меняем корень и восстанавливаем исходную цепочку через полный URI
        runOnIdle { navigator.openAsNewRoot(ReplacementRootScreen) }
        runOnIdle { navigator.restoreDeepLink(deepLink) }
        runOnIdle {
            assertRoutes(navigator, StartScreen, ArgumentsScreen)
            assertEquals(listOf(StartArgs, args), navigator.backStack.toList())
        }

        // Проверяем, что невалидные URI не изменяют текущий back stack частично
        runOnIdle {
            val beforeFailure = navigator.backStack.toList()
            val failures = listOf(
                runCatching { navigator.restoreDeepLink("unknown") }.exceptionOrNull(),
                runCatching { navigator.restoreDeepLink("app://automaton/arguments/%%%") }.exceptionOrNull(),
                runCatching {
                    val oversized = "a".repeat(BaseScreen.MAX_ENCODED_ARGS_LENGTH + 1)
                    navigator.restoreDeepLink("app://automaton/arguments/$oversized")
                }.exceptionOrNull(),
            )
            failures.forEach { failure -> assertTrue(failure is IllegalArgumentException) }
            assertEquals(beforeFailure, navigator.backStack.toList())
        }
    }

    @Test
    @DisplayName("Dialogs отображаются через scene metadata и закрываются независимо друг от друга")
    fun dialogSceneLifecycle() = runComposeUiTest {
        val navigator = installNavigator()

        // Открываем обычный dialog, а затем dialog с аргументами поверх него
        runOnIdle { navigator.open(TestDialogScreen) }
        onNodeWithTag("dialog").assertIsDisplayed()
        runOnIdle { navigator.open(DialogArgumentsScreen, DialogArgumentsScreen.Args("payload")) }
        onNodeWithTag("dialog_arguments").assertIsDisplayed()

        // Закрываем верхний dialog и проверяем сохранение предыдущего
        runOnIdle { navigator.close() }
        onNodeWithTag("dialog_arguments").assertDoesNotExist()
        onNodeWithTag("dialog").assertIsDisplayed()

        // Закрываем оставшийся dialog
        runOnIdle { navigator.close() }
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    @DisplayName("observeCurrentPath испускает URI-path при изменении back stack")
    fun observeCurrentPathUpdates() = runComposeUiTest {
        val navigator = installNavigator()
        val args = ArgumentsScreen.Args("42")

        // Проверяем начальный path и path после открытия экрана с аргументами
        assertEquals("start", runBlocking { navigator.observeCurrentPath().first() })
        runOnIdle { navigator.open(ArgumentsScreen, args) }
        assertEquals(
            "start/arguments/${ArgumentsScreen.encodeArgs(args)}",
            runBlocking { navigator.observeCurrentPath().first() },
        )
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
            assertBreadcrumbs(navigator, StartScreen, PlainScreen, ArgumentsScreen, ArgumentsScreen)
            assertEquals(listOf("args:first", "args:second"), ViewModelRegistry.created.filter { it.startsWith("args:") })
        }

        // Возвращаемся к выбранному экрану и заменяем весь стек новым корнем
        runOnIdle { navigator.close(PlainScreen) }
        runOnIdle {
            assertRoutes(navigator, StartScreen, PlainScreen)
            assertBreadcrumbs(navigator, StartScreen, PlainScreen)
        }
        runOnIdle { navigator.openAsNewRoot(ReplacementRootScreen) }
        runOnIdle {
            assertRoutes(navigator, ReplacementRootScreen)
            assertBreadcrumbs(navigator, ReplacementRootScreen)
        }

        // Фиксируем текущее поведение: Back на корневом экране очищает стек
        runOnIdle { navigator.close() }
        runOnIdle {
            assertRoutes(navigator)
            assertBreadcrumbs(navigator)
        }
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
                    deepLinkScheme = "app",
                    deepLinkAuthority = "automaton",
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

    private fun assertBreadcrumbs(navigator: AppNavigator, vararg expected: BaseScreen<*, *, *, *, *>) {
        val actual = runBlocking {
            navigator.observeBreadcrumbNames().first().map { it.first }
        }
        assertEquals(expected.map { it.screenName }, actual)
    }

    private fun assertRoutes(navigator: AppNavigator, vararg expected: BaseScreen<*, *, *, *, *>) {
        assertEquals(
            expected.map { it.screenName },
            navigator.backStack.map { args -> testRegistry.screenByArgs(args)?.screenName },
        )
    }
}

private class TestState : ScreenState()
private abstract class TestEvents : ScreenEvents()
private interface TestActions : DialogScreenActions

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

    override fun onDismiss() = Unit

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

    override fun onDismiss() = Unit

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
//    override fun
    override suspend fun breadcrumbName(): String {
        return "home"
    }

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("start") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

private class NamedRootScreen(
    override val screenName: String,
) : BaseRootScreen<StartArgs, TestState, TestEvents, TestActions>(
    StartArgs::class,
    StartArgs.serializer(),
    StartArgs,
) {
    override suspend fun breadcrumbName(): String = screenName

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel(screenName) }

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
    override suspend fun breadcrumbName(): String = "home"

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
    override suspend fun breadcrumbName(): String = "home"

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
    override suspend fun breadcrumbName(): String = "home"

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("replacement") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) = Unit
}

@Serializable
private data object TestDialogArgs : ScreenArgs()

private object TestDialogScreen : DialogScreenNoArgs<TestDialogArgs, TestState, TestEvents, TestActions, Nothing>(
    TestDialogArgs::class,
    TestDialogArgs.serializer(),
    TestDialogArgs,
) {
    override val screenName = "dialog"
    override suspend fun breadcrumbName(): String = "home"

    @Composable
    override fun makeViewModel(): TrackingViewModel = viewModel { TrackingViewModel("dialog") }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) {
        BasicText(text = "Dialog", modifier = Modifier.testTag("dialog"))
    }
}

private class DialogArgumentsViewModel(
    args: DialogArgumentsScreen.Args,
) : ViewModelWithArgs<DialogArgumentsScreen.Args, TestState, TestEvents, TestActions>(
    loggerFactory = LoggerFactory(),
    name = "dialog:${args.value}",
    args = args,
), TestActions {
    override fun initialState(): TestState = TestState()

    override fun onDismiss() = Unit
}

private object DialogArgumentsScreen :
    DialogScreenWithArgs<DialogArgumentsScreen.Args, TestState, TestEvents, TestActions, Nothing>(
        Args::class,
        Args.serializer(),
    ) {
    @Serializable
    data class Args(val value: String) : ScreenArgs()

    override val screenName = "dialog_arguments"
    override suspend fun breadcrumbName(): String = "home"

    @Composable
    override fun makeViewModelWithArgs(args: Args): DialogArgumentsViewModel {
        return viewModel { DialogArgumentsViewModel(args) }
    }

    override suspend fun events(event: TestEvents, actions: TestActions, appNavigator: AppNavigator) = Unit

    @Composable
    override fun Screen(state: TestState, actions: TestActions) {
        BasicText(text = "Dialog arguments", modifier = Modifier.testTag("dialog_arguments"))
    }
}

private val testScreens: Set<BaseScreen<*, *, *, *, *>> = setOf(
    StartScreen,
    PlainScreen,
    ArgumentsScreen,
    ReplacementRootScreen,
    TestDialogScreen,
    DialogArgumentsScreen,
)

private val testRegistry = ScreenRegistry(testScreens)
private val testSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = testRegistry.serializersModule
}
