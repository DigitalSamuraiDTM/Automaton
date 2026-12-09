package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import androidx.compose.runtime.Composable
import com.digitalsamurai.automaton.saas.client.core.navigation.AppNavigator
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.reflect.KClass

/** Презентация базового экрана и принадлежащих ему навигационных аргументов. */
public abstract class BaseScreen<ARGS : ScreenArgs, STATE : ScreenState, EVENTS : ScreenEvents, ACTIONS : ScreenActions, RESULT : ScreenResult> {

    /** Стабильное имя экрана в навигационном URI. */
    public abstract val screenName: String

    /** Тип аргументов, принадлежащих этому экрану. */
    public abstract val argsType: KClass<ARGS>

    /** Serializer аргументов, принадлежащих этому экрану. */
    public abstract val argsSerializer: KSerializer<ARGS>

    /** Бренд сервиса, отображаемый при нахождении экрана в основном контенте. */
    public open val brand: ScreenBrand get() = ScreenBrand.DEFAULT

    /** Metadata, передаваемая в NavEntry этого экрана. */
    public open val navEntryMetadata: Map<String, Any> get() = emptyMap()

    /**
     * Формирует строковый route с аргументами экрана.
     *
     * @param args аргументы открываемого экрана.
     * @return route с сериализованными аргументами.
     */
    public open fun getNavigationRoute(args: ARGS): String {
        return "$screenName/${encodeArgs(args)}"
    }

    /**
     * Кодирует аргументы экрана для строкового представления.
     *
     * @param args аргументы открываемого экрана.
     * @return Base64 URL-safe сериализованные аргументы.
     */
    @OptIn(ExperimentalEncodingApi::class)
    public fun encodeArgs(args: ARGS): String {
        val encodedJsonArgs = Json.encodeToString(argsSerializer, args)
        return Base64.UrlSafe.encode(encodedJsonArgs.encodeToByteArray())
    }

    /**
     * Восстанавливает аргументы из строкового представления.
     *
     * @param value Base64 URL-safe сериализованные аргументы.
     * @return аргументы этого экрана.
     * @throws IllegalArgumentException при повреждённых или чрезмерно длинных аргументах.
     */
    @OptIn(ExperimentalEncodingApi::class)
    public fun decodeArgs(value: String): ARGS {
        require(value.length <= MAX_ENCODED_ARGS_LENGTH) {
            "Arguments for $screenName exceed $MAX_ENCODED_ARGS_LENGTH characters"
        }
        try {
            val decodedBase64 = Base64.UrlSafe.decode(value)
            val json = Json { ignoreUnknownKeys = true }
            return json.decodeFromString(argsSerializer, decodedBase64.decodeToString())
        } catch (exception: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid arguments for $screenName", exception)
        }
    }

    /** Отображает экран с переданными аргументами. */
    @Composable
    public abstract fun NavToScreen(
        args: ARGS,
        appNavigator: AppNavigator,
        actionBar: @Composable (@Composable (modifier: androidx.compose.ui.Modifier) -> Unit) -> Unit,
    )

    @Composable
    public abstract fun Screen(state: STATE, actions: ACTIONS)

    public abstract suspend fun events(event: EVENTS, actions: ACTIONS, appNavigator: AppNavigator)

    public companion object {
        public const val MAX_ENCODED_ARGS_LENGTH: Int = 16_384
    }
}
