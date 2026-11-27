package com.digitalsamurai.automaton.saas.client.app.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin

/**
 * Инициализирует dependency injection приложения.
 *
 * @return сконфигурированный экземпляр Koin.
 */
internal fun diInit(): KoinApplication {
    return startKoin {
        modules(diMainModule)
    }
}
