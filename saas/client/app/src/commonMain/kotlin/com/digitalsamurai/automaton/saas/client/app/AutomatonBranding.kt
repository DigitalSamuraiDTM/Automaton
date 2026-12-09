package com.digitalsamurai.automaton.saas.client.app

import androidx.compose.ui.graphics.Color
import automaton.saas.client.app.generated.resources.Res
import automaton.saas.client.app.generated.resources.logo_creator
import automaton.saas.client.app.generated.resources.logo_default
import automaton.saas.client.app.generated.resources.logo_grabber
import com.digitalsamurai.automaton.saas.client.core.navigation.screen.ScreenBrand
import com.digitalsamurai.gravityui.theme.colors.GravityBrandPalette
import org.jetbrains.compose.resources.DrawableResource

/** @return Gravity brand-палитра, соответствующая сервису экрана. */
internal fun ScreenBrand.toBrandPalette(): GravityBrandPalette {
    val color = when (this) {
        ScreenBrand.DEFAULT -> Color(0xff808080)
        ScreenBrand.CREATOR -> Color(0xffe8363e)
        ScreenBrand.GRABBER -> Color(0xff36e89d)
    }
    return GravityBrandPalette(color)
}

/** @return логотип сервиса, выбранный Compose resources по текущей теме. */
internal fun ScreenBrand.logo(): DrawableResource {
    return when (this) {
        ScreenBrand.DEFAULT -> Res.drawable.logo_default
        ScreenBrand.CREATOR -> Res.drawable.logo_creator
        ScreenBrand.GRABBER -> Res.drawable.logo_grabber
    }
}
