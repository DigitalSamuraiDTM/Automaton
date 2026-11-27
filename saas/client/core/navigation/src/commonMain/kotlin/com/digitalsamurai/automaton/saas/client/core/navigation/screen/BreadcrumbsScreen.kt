package com.digitalsamurai.automaton.saas.client.core.navigation.screen

import org.jetbrains.compose.resources.StringResource

public interface BreadcrumbsScreen {

    // Имя экрана для хлебных крошек
    public val breadcrumbName: StringResource

    public companion object {
        public const val BREADCRUMB_KEY: String = "BREADCRUMB_KEY"
    }

    public data class Breadcrumb(
        val screenRoute: String,
        val name: StringResource
    )
}
