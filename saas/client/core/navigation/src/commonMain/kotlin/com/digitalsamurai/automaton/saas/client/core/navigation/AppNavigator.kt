package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.navigation.NavHostController
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BreadcrumbsScreen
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
 * TODO: результат может никогда не дойти и мы встанем в бесконечный suspend, если экран его не передаст
 *   Надо обязать экраны обязательно передавать результат при навигации
 */
public class AppNavigator(
    public val navHostController: NavHostController,
    public val screens: Set<BaseScreen<*, *, *, *>>,
    public val globalResultProvider: GlobalResultProvider,
) {

    public fun navigateToNewRoot(rootScreen: BaseRootScreen<*, *, *>) {
        navHostController.navigate(rootScreen.screenRoute) {
            popUpTo(0) { inclusive = true }
        }
        (rootScreen as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
    }

    public fun navigate(screen: ScreenNoArgs<*, *, *, *>) {
        navHostController.navigate(screen.screenRoute)
        (screen as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
    }

    /**
     * Делает навигацию на экран с ожиданием результата
     */
    public suspend inline fun <reified R : ScreenResult> navigate(
        screen: ScreenNoArgs<*, *, *, R>,
        onResult: (R) -> Unit,
    ) {
        navHostController.currentBackStack
        navHostController.navigate(screen.screenRoute)
        (screen as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public suspend inline fun <reified R : ScreenResult> navigate(
        screen: DialogScreenNoArgs<*, *, *, R>,
        onResult: (R) -> Unit,
    ) {
        navHostController.navigate(screen.screenRoute)
        (screen as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public fun <T : ScreenArgs> navigate(
        screenWithArgs: DialogScreenWithArgs<T, *, *, *, *>,
        args: T,
    ) {
        navHostController.navigate(screenWithArgs.getNavigationRoute(args))
        (screenWithArgs as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
    }

    public suspend inline fun <T : ScreenArgs, reified R : ScreenResult> navigate(
        screenWithArgs: DialogScreenWithArgs<T, *, *, *, R>,
        args: T,
        onResult: (R) -> Unit,
    ) {
        navHostController.navigate(screenWithArgs.getNavigationRoute(args))
        (screenWithArgs as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
        val result = globalResultProvider.listen().filterIsInstance<R>().first()
        onResult(result)
    }

    public fun <T : ScreenArgs> navigate(screenWithArgs: ScreenWithArgs<T, *, *, *, *>, args: T) {
        navHostController.navigate(screenWithArgs.getNavigationRoute(args))
        (screenWithArgs as? BreadcrumbsScreen)?.let(::updateStackTopBreadcrumb)
    }

    // TODO этой функцией нельзя пользоваться. Мы предполагаем тут, что результат будет всегда какой-нибудь
    //  Но это неправда, потому что если мы вызываем navigateBack в котором popBackStack, то он просто дропнет экраны
    //  и ожидание результата зависнет в воздухе. Кажется, что результат не может быть частью обычного экрана (или может?)
    //  Надо об этом будет еще раз подумать
//    public suspend inline fun <T : ScreenArgs, reified R : ScreenResult> navigate(
//        screenWithArgs: ScreenWithArgs<T, *, *, *, R>,
//        args: T,
//        onResult: (R) -> Unit
//    ) {
//        navHostController.navigate(screenWithArgs.getNavigationRoute(args))
//        navHostController.currentBackStackEntry?.savedStateHandle?.set(
//            SCREEN_BREADCRUMB_KEY,
//            screenWithArgs.nameRes
//        )
//        val result = globalResultProvider.listen().filterIsInstance<R>().first()
//        onResult(result)
//    }

    public fun navigateBack() {
        navHostController.popBackStack()
    }

    public fun navigateBack(screen: BaseScreen<*, *, *, *>) {
        navHostController.popBackStack(screen.screenRoute, false)
    }

    public fun findScreenByRoute(route: String): BaseScreen<*, *, *, *>? {
        return screens.find { it.screenRoute == route }
    }

    /**
     * Обновляет хлебную крошку на экране, который лежит в самом верху стека навигации
     */
    public fun updateStackTopBreadcrumb(breadcrumbsScreen: BreadcrumbsScreen) {
        navHostController.currentBackStackEntry?.savedStateHandle?.set(
            BreadcrumbsScreen.BREADCRUMB_KEY,
            breadcrumbsScreen.breadcrumbName,
        )
    }

    /**
     * @return пара route и ресурс
     */
    public fun observeBreadcrumbNames(): Flow<List<Pair<String, StringResource>>> {
        return navHostController.currentBackStack.map { backstack ->
            backstack.filter { it.destination.route != null }
                .mapNotNull { entry ->
                    entry.savedStateHandle.get<StringResource>(BreadcrumbsScreen.BREADCRUMB_KEY)?.let {
                        Pair(entry.destination.route!!, it)
                    }
                }
        }
    }
}
