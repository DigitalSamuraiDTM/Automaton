package com.digitalsamurai.automaton.saas.client.core.tools.ext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

public fun String.addRequiredSymbol(): AnnotatedString {
    return buildAnnotatedString {
        append(this@addRequiredSymbol)
        withStyle(style = SpanStyle(Color.Red)) {
            append("*")
        }
    }
}

// TODO добавить проверку coerse, иначе взорвется при переполнении значения байтов инта
public fun String.intOnly(): Int? {
    val filtered = this.filter { it.isDigit() }
    return if (filtered == "") null else filtered.toInt()
}