package com.digitalsamurai.automaton.saas.client.core.window

import com.digitalsamurai.automaton.saas.client.core.window.models.WindowState
import kotlinx.browser.window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.w3c.dom.Document

internal class WasmWindowManager: WindowManager {
    private val windowState = MutableStateFlow(
        WindowState(
            height = window.innerHeight,
            width = window.innerWidth,
            type = window.document.fullScreenElementToType(),
        )
    )
    init {
        window.document.onfullscreenchange = {
            windowState.update {
                it.copy(
                    type = window.document.fullScreenElementToType(),
                )
            }
        }
        window.onresize = {
            windowState.update {
                it.copy(
                    width = window.innerWidth,
                    height = window.innerHeight,
                )
            }
        }
    }
    override fun observeWindowState(): StateFlow<WindowState> = windowState

    private fun Document.fullScreenElementToType(): WindowState.Type {
        return if (this.fullscreenElement == null) {
            WindowState.Type.FULL_SCREEN
        } else {
            WindowState.Type.FLOATING
        }
    }
}