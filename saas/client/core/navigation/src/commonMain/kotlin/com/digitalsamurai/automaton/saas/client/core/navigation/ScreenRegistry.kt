package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.navigation3.runtime.NavKey
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BreadcrumbsScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenWithArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenWithArgs
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.reflect.KClass

/** Единый источник связей между экранами, их ARGS, URI и serializers. */
public class ScreenRegistry(
    screens: Set<BaseScreen<*, *, *, *, *>>,
) {

    public val screens: Set<BaseScreen<*, *, *, *, *>> = screens.toSet()

    private val screensByName: Map<String, BaseScreen<*, *, *, *, *>>
    private val screensByRoute: Map<String, BaseScreen<*, *, *, *, *>>
    private val screensByArgsType: Map<KClass<out ScreenArgs>, BaseScreen<*, *, *, *, *>>

    /** Serializers всех зарегистрированных ARGS для сохранения типизированного back stack. */
    public val serializersModule: SerializersModule

    init {
        require(screens.map { it.screenName }.distinct().size == screens.size) {
            "Screen names must be unique"
        }
        require(screens.map { it.screenRoute }.distinct().size == screens.size) {
            "Screen routes must be unique"
        }
        require(screens.map { it.argsType }.distinct().size == screens.size) {
            "Screen argument types must be unique"
        }

        screensByName = this.screens.associateBy { it.screenName }
        screensByRoute = this.screens.associateBy { it.screenRoute }
        screensByArgsType = this.screens.associateBy { it.argsType }
        serializersModule = SerializersModule {
            polymorphic(NavKey::class) {
                this@ScreenRegistry.screens.forEach { screen ->
                    screen.registerSerializer(this)
                }
            }
            polymorphic(ScreenArgs::class) {
                this@ScreenRegistry.screens.forEach { screen ->
                    screen.registerScreenArgsSerializer(this)
                }
            }
        }
    }

    public constructor(
        vararg screens: BaseScreen<*, *, *, *, *>,
    ) : this(screens.toSet())

    /** @return экран с указанным стабильным именем или null. */
    public fun screenByName(screenName: String): BaseScreen<*, *, *, *, *>? = screensByName[screenName]

    /** @return экран с указанным строковым route или null. */
    public fun screenByRoute(screenRoute: String): BaseScreen<*, *, *, *, *>? = screensByRoute[screenRoute]

    /** @return экран, которому принадлежат указанные ARGS, или null. */
    public fun screenByArgs(args: ScreenArgs): BaseScreen<*, *, *, *, *>? = screensByArgsType[args::class]

    /** @return экран по типу его ARGS или null. */
    public fun screenByArgsType(
        argsType: KClass<out ScreenArgs>,
    ): BaseScreen<*, *, *, *, *>? = screensByArgsType[argsType]

    /** Формирует относительный route экрана из его ARGS. */
    public fun navigationRoute(args: ScreenArgs): String {
        val screen = screenByArgs(args) ?: error("No screen registered for ${args::class}")
        return navigationRoute(screen, args)
    }

    /** Формирует относительный deep link path для последовательности экранов. */
    public fun encodeBackStack(args: List<ScreenArgs>): String {
        return args.joinToString(separator = "/", transform = ::navigationRoute)
    }

    /**
     * Декодирует относительный deep link path в ARGS зарегистрированных экранов.
     *
     * @return полностью проверенная последовательность ARGS.
     */
    public fun decodeBackStack(path: String): List<ScreenArgs> {
        if (path.isBlank()) return emptyList()

        val segments = path.trim('/').split('/')
        val result = mutableListOf<ScreenArgs>()
        var index = 0
        while (index < segments.size) {
            val screenName = segments[index]
            val screen = requireNotNull(screenByName(screenName)) {
                "No screen registered for $screenName"
            }
            when (screen) {
                is ScreenNoArgs<*, *, *, *, *> -> {
                    result += screen.noArgs
                    index++
                }

                is ScreenWithArgs<*, *, *, *, *> -> {
                    require(index + 1 < segments.size) {
                        "No arguments provided for $screenName"
                    }
                    result += decodeArgs(screen, segments[index + 1])
                    index += 2
                }

                else -> error("Unsupported screen type ${screen::class}")
            }
        }
        return result
    }

    /**
     * Формирует полный диплинк для последовательности экранов.
     *
     * @param args ARGS экранов.
     * @param scheme схема URI.
     * @param authority authority URI.
     * @return полный диплинк.
     */
    public fun encodeDeepLink(
        args: List<ScreenArgs>,
        scheme: String,
        authority: String,
    ): String = "$scheme://$authority/${encodeBackStack(args)}"

    /**
     * Извлекает path из URI и декодирует его через общий registry.
     * Проверка допустимых scheme и authority выполняется платформенным адаптером.
     *
     * @return полностью проверенная последовательность ARGS.
     */
    public fun decodeDeepLink(uri: String): List<ScreenArgs> {
        return decodeBackStack(deepLinkPath(uri))
    }

    private fun deepLinkPath(uri: String): String {
        val pathOnly = uri.substringBefore('#').substringBefore('?')
        val schemeEnd = pathOnly.indexOf("://")
        if (schemeEnd < 0) return pathOnly

        val afterScheme = pathOnly.substring(schemeEnd + 3)
        val pathStart = afterScheme.indexOf('/')
        return if (pathStart < 0) "" else afterScheme.substring(pathStart + 1)
    }

    /** @return true, если экран является корневым. */
    public fun isRoot(screen: BaseScreen<*, *, *, *, *>): Boolean = screen is BaseRootScreen<*, *, *, *>

    /** @return true, если экран отображается как dialog. */
    public fun isDialog(screen: BaseScreen<*, *, *, *, *>): Boolean {
        return screen is DialogScreenNoArgs<*, *, *, *, *> || screen is DialogScreenWithArgs<*, *, *, *, *>
    }

    /** @return ресурс breadcrumb экрана или null, если экран его не предоставляет. */
    public suspend fun breadcrumbName(screen: BaseScreen<*, *, *, *, *>): String? {
        return (screen as? BreadcrumbsScreen)?.breadcrumbName()
    }
}

private fun <ARGS : ScreenArgs> BaseScreen<ARGS, *, *, *, *>.registerSerializer(
    builder: PolymorphicModuleBuilder<NavKey>,
) {
    builder.subclass(argsType, argsSerializer)
}

private fun <ARGS : ScreenArgs> BaseScreen<ARGS, *, *, *, *>.registerScreenArgsSerializer(
    builder: PolymorphicModuleBuilder<ScreenArgs>,
) {
    builder.subclass(argsType, argsSerializer)
}

private fun <ARGS : ScreenArgs> navigationRoute(
    screen: BaseScreen<ARGS, *, *, *, *>,
    args: ScreenArgs,
): String {
    require(screen.argsType.isInstance(args)) {
        "Arguments ${args::class} do not belong to ${screen.screenName}"
    }
    @Suppress("UNCHECKED_CAST")
    return screen.getNavigationRoute(args as ARGS)
}

private fun <ARGS : ScreenArgs> decodeArgs(
    screen: BaseScreen<ARGS, *, *, *, *>,
    value: String,
): ARGS = screen.decodeArgs(value)
