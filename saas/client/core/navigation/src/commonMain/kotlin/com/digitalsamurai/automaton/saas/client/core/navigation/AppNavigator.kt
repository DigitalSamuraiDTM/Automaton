package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavBackStack
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenWithArgs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource

/**
 * TODO: результат может никогда не дойти и мы встанем в бесконечный suspend, если экран его не передаст.
 * Надо обязать экраны обязательно передавать результат при навигации.
 */
public class AppNavigator(
    public val backStack: NavBackStack<ScreenArgs>,
    public val registry: ScreenRegistry,
    public val globalResultProvider: GlobalResultProvider,
) {

    public fun navigateToNewRoot(rootScreen: BaseRootScreen<*, *, *, *>) {
        backStack.clear()
        backStack.add(rootScreen.noArgs)
    }

    public fun navigate(screen: ScreenNoArgs<*, *, *, *, *>) {
        backStack.add(screen.noArgs)
    }

    /** Делает навигацию на экран с ожиданием результата. */
    public suspend inline fun <reified R : ScreenResult> navigate(
        screen: ScreenNoArgs<*, *, *, *, R>,
        onResult: (R) -> Unit,
    ) {
        backStack.add(screen.noArgs)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public suspend inline fun <reified R : ScreenResult> navigate(
        screen: DialogScreenNoArgs<*, *, *, *, R>,
        onResult: (R) -> Unit,
    ) {
        backStack.add(screen.noArgs)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public fun <T : ScreenArgs> navigate(
        screenWithArgs: DialogScreenWithArgs<T, *, *, *, *>,
        args: T,
    ) {
        backStack.add(args)
    }

    public suspend inline fun <T : ScreenArgs, reified R : ScreenResult> navigate(
        screenWithArgs: DialogScreenWithArgs<T, *, *, *, R>,
        args: T,
        onResult: (R) -> Unit,
    ) {
        backStack.add(args)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public fun <T : ScreenArgs> navigate(screenWithArgs: ScreenWithArgs<T, *, *, *, *>, args: T) {
        backStack.add(args)
    }

    public fun navigateBack() {
        backStack.removeLastOrNull()
    }

    public fun navigateBack(screen: BaseScreen<*, *, *, *, *>) {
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
    public fun observeBreadcrumbNames(): Flow<List<Pair<String, StringResource>>> {
        return snapshotFlow { backStack.toList() }.map { argsList ->
            argsList.mapNotNull { args ->
                val screen = registry.screenByArgs(args) ?: return@mapNotNull null
                registry.breadcrumbName(screen)?.let { breadcrumbName ->
                    screen.screenRoute to breadcrumbName
                }
            }
        }
    }
}
