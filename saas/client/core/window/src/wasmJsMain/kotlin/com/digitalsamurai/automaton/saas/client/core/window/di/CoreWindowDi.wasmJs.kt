package com.digitalsamurai.automaton.saas.client.core.window.di

import com.digitalsamurai.automaton.saas.client.core.window.WasmWindowManager
import com.digitalsamurai.automaton.saas.client.core.window.WindowManager
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.module

public actual fun KoinApplication.coreWindowDi(): Module {
    return module {
        single<WindowManager> { WasmWindowManager() }
    }
}