package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.navigation3.runtime.NavKey
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseRootScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BaseScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.BreadcrumbsScreen
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenNoArgs
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.dialog.DialogScreenWithArgs
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.jetbrains.compose.resources.StringResource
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
        }
    }

    public constructor(
        vararg screens: BaseScreen<*, *, *, *, *>,
    ) : this(screens.toSet())

    /** @return экран с указанным стабильным именем или null. */
    public fun screenByName(screenName: String): BaseScreen<*, *, *, *, *>? = screensByName[screenName]

    /** @return экран с указанным текущим Navigation 2 route или null. */
    public fun screenByRoute(screenRoute: String): BaseScreen<*, *, *, *, *>? = screensByRoute[screenRoute]

    /** @return экран, которому принадлежат указанные ARGS, или null. */
    public fun screenByArgs(args: ScreenArgs): BaseScreen<*, *, *, *, *>? = screensByArgsType[args::class]

    /** @return экран по типу его ARGS или null. */
    public fun screenByArgsType(
        argsType: KClass<out ScreenArgs>,
    ): BaseScreen<*, *, *, *, *>? = screensByArgsType[argsType]

    /** @return true, если экран является корневым. */
    public fun isRoot(screen: BaseScreen<*, *, *, *, *>): Boolean = screen is BaseRootScreen<*, *, *, *>

    /** @return true, если экран отображается как dialog. */
    public fun isDialog(screen: BaseScreen<*, *, *, *, *>): Boolean {
        return screen is DialogScreenNoArgs<*, *, *, *, *> || screen is DialogScreenWithArgs<*, *, *, *, *>
    }

    /** @return ресурс breadcrumb экрана или null, если экран его не предоставляет. */
    public fun breadcrumbName(screen: BaseScreen<*, *, *, *, *>): StringResource? {
        return (screen as? BreadcrumbsScreen)?.breadcrumbName
    }
}

private fun <ARGS : ScreenArgs> BaseScreen<ARGS, *, *, *, *>.registerSerializer(
    builder: PolymorphicModuleBuilder<NavKey>,
) {
    builder.subclass(argsType, argsSerializer)
}
