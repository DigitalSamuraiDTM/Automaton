package com.digitalsamurai.automaton.saas.client.core.window

import com.digitalsamurai.automaton.saas.client.core.window.models.WindowState
import kotlinx.coroutines.flow.StateFlow

public interface WindowManager {
    public fun observeWindowState(): StateFlow<WindowState>
}