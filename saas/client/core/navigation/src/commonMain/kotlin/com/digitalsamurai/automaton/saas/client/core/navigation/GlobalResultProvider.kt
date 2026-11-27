package com.digitalsamurai.automaton.saas.client.core.navigation

import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenResult
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * К сожалению [SavedStateHandle] работает очень криво на десктопе и может работать нестабильно
 * на вебе. Поэтому в качестве альтернативы делаю глобальный слушатель результата, который можно будет фильтровать по необходимости
 * [https://github.com/InsertKoinIO/koin/issues/2036]
 *
 */
public class GlobalResultProvider {

    private val resultFlow = MutableSharedFlow<ScreenResult>(
        extraBufferCapacity = Int.MAX_VALUE,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    public suspend fun result(result: ScreenResult) {
        resultFlow.emit(result)
    }

    public fun listen(): SharedFlow<ScreenResult> = resultFlow
}
