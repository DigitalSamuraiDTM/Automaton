package com.digitalsamurai.automaton.saas.client.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.savedstate.serialization.SavedStateConfiguration
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenArgs
import kotlinx.serialization.PolymorphicSerializer

/**
 * Создаёт сохраняемый back stack из ARGS зарегистрированных экранов.
 *
 * @param configuration конфигурация с serializers из ScreenRegistry.
 * @param elements начальные аргументы экранов.
 * @return типизированный сохраняемый back stack.
 */
@Composable
public fun rememberScreenBackStack(
    configuration: SavedStateConfiguration,
    vararg elements: ScreenArgs,
): NavBackStack<ScreenArgs> {
    return rememberSerializable(
        configuration = configuration,
        serializer = NavBackStackSerializer(PolymorphicSerializer(ScreenArgs::class)),
    ) {
        NavBackStack(*elements)
    }
}
