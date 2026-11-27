package com.digitalsamurai.automaton.saas.client.core.tools.ext


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

public fun Modifier.drawTopLine(): Modifier {
    return drawBehind {
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f)
        )
    }
}

public fun Modifier.drawEndLine(): Modifier {
    return drawBehind {
        drawLine(
            color = Color.LightGray,
            start = Offset(size.width, 0f),
            end = Offset(
                size.width, size.height
            )
        )
    }
}

public fun Modifier.drawBottomLine(paddings: PaddingValues = PaddingValues(0.dp)): Modifier {
    return drawBehind {
        drawLine(
            color = Color(0xffdbdbdb),
            start = Offset(paddings.calculateStartPadding(LayoutDirection.Ltr).toPx(), size.height),
            end = Offset(
                size.width - paddings.calculateEndPadding(LayoutDirection.Ltr).toPx(), size.height
            )
        )
    }
}


public fun Modifier.noClickable(): Modifier {
    return clickable(enabled = false) {}
}

public fun Modifier.applyIf(
    condition: Boolean,
    apply: Modifier.() -> Modifier,
    elseApply: (Modifier.() -> Modifier)? = null
): Modifier {
    return if (condition) {
        this.apply()
    } else {
        if (elseApply != null) this.elseApply() else this
    }
}

@Composable
public fun Float.pxToDp(): Dp {
    return (this / LocalDensity.current.density).dp
}