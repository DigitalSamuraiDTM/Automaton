package com.digitalsamurai.automaton.saas.client.core.window

import com.digitalsamurai.automaton.saas.client.core.window.models.WindowState
import kotlinx.coroutines.flow.StateFlow
import java.awt.Window

internal class JvmWindowManager: WindowManager {

    init {
    }
    override fun observeWindowState(): StateFlow<WindowState> {
        TODO("Not yet implemented")
    }
}