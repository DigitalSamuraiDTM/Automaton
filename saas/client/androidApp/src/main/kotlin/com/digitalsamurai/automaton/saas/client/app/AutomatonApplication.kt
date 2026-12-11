package com.digitalsamurai.automaton.saas.client.app

import android.app.Application
import com.digitalsamurai.automaton.saas.client.app.di.diInit

class AutomatonApplication : Application() {
    /** Инициализирует общий DI один раз за жизненный цикл процесса. */
    override fun onCreate() {
        super.onCreate()
        diInit()
    }
}
