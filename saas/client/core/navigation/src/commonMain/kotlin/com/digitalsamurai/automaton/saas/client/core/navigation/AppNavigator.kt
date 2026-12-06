package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavBackStack
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * TODO: результат может никогда не дойти и мы встанем в бесконечный suspend, если экран его не передаст.
 * Надо обязать экраны обязательно передавать результат при навигации.
 */
public class AppNavigator(
    public val backStack: NavBackStack<ScreenArgs>,
    public val registry: ScreenRegistry,
    public val globalResultProvider: GlobalResultProvider,
    public val deepLinkScheme: String,
    public val deepLinkAuthority: String,
) {

    /** Открывает экран с принадлежащими ему пустыми аргументами. */
    public fun open(screen: ScreenNoArgs<*, *, *, *, *>) {
        ensureRegistered(screen, screen.noArgs)
        backStack.add(screen.noArgs)
    }

    /** Открывает экран с аргументами. */
    public fun <T : ScreenArgs> open(screen: ScreenWithArgs<T, *, *, *, *>, args: T) {
        ensureRegistered(screen, args)
        backStack.add(args)
    }

    /** Открывает экран и ожидает его типизированный результат. */
    public suspend inline fun <reified R : ScreenResult> open(
        screen: ScreenNoArgs<*, *, *, *, R>,
        onResult: (R) -> Unit,
    ) {
        open(screen)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    /** Открывает экран с аргументами и ожидает его типизированный результат. */
    public suspend inline fun <T : ScreenArgs, reified R : ScreenResult> open(
        screen: ScreenWithArgs<T, *, *, *, R>,
        args: T,
        onResult: (R) -> Unit,
    ) {
        open(screen, args)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    /** Заменяет весь back stack новым корневым экраном. */
    public fun openAsNewRoot(rootScreen: BaseRootScreen<*, *, *, *>) {
        restore(listOf(rootScreen.noArgs))
    }

    /** Атомарно заменяет back stack после проверки всех зарегистрированных ARGS. */
    public fun restore(args: List<ScreenArgs>) {
        args.forEach { item ->
            require(registry.screenByArgs(item) != null) {
                "No screen registered for ${item::class}"
            }
        }
        backStack.clear()
        backStack.addAll(args)
    }

    /** Восстанавливает back stack из относительного deep link path через общий registry. */
    public fun restore(path: String) {
        restore(registry.decodeBackStack(path))
    }

    /** @return относительный deep link path текущего back stack. */
    public fun currentPath(): String = registry.encodeBackStack(backStack)

    /** Восстанавливает back stack из полного URI через общий deep link resolver. */
    public fun restoreDeepLink(uri: String) {
        restore(registry.decodeDeepLink(uri))
    }

    /** @return полный диплинк текущего back stack. */
    public fun currentDeepLink(): String {
        return registry.encodeDeepLink(backStack, deepLinkScheme, deepLinkAuthority)
    }

    /** Закрывает текущий экран, удаляя его ARGS из back stack. */
    public fun close() {
        backStack.removeLastOrNull()
    }

    /**
     * Закрывает все экраны выше последнего экземпляра указанного экрана.
     *
     * @param screen экран, который должен остаться наверху back stack.
     */
    public fun close(screen: BaseScreen<*, *, *, *, *>) {
        val targetIndex = backStack.indexOfLast { args ->
            registry.screenByArgs(args) == screen
        }
        if (targetIndex >= 0) {
            while (backStack.size > targetIndex + 1) {
                backStack.removeLastOrNull()
            }
        }
    }

    public fun findScreenByRoute(route: String): BaseScreen<*, *, *, *, *>? {
        return registry.screenByRoute(route)
    }

    /** @return пары route и ресурс для текущего типизированного back stack. */
    public fun observeBreadcrumbNames(): Flow<List<Pair<String, String>>> {
        return snapshotFlow { backStack.toList() }.map { argsList ->
            argsList.mapNotNull { args ->
                val screen = registry.screenByArgs(args) ?: return@mapNotNull null
                registry.breadcrumbName(screen)?.let { breadcrumbName ->
                    screen.screenRoute to breadcrumbName
                }
            }
        }
    }

    private fun ensureRegistered(screen: BaseScreen<*, *, *, *, *>, args: ScreenArgs) {
        require(registry.screenByArgs(args) == screen) {
            "Arguments ${args::class} do not belong to the registered ${screen.screenName}"
        }
    }
}
