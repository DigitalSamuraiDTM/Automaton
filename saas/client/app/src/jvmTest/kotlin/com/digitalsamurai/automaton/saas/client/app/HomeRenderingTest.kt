package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.digitalsamurai.automaton.saas.client.app.di.diInit
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@OptIn(ExperimentalTestApi::class)
internal class HomeRenderingTest {

    @Test
    @DisplayName("Главный экран отображается внутри навигационного каркаса")
    fun homeScreenIsDisplayed() = runComposeUiTest {
        diInit()
        setContent {
            App(initialDeepLink = null)
        }

        onNodeWithText("Hello World").assertIsDisplayed()
    }
}
