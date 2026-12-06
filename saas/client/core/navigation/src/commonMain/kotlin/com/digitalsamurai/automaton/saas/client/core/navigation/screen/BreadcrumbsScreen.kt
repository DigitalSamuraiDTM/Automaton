package com.digitalsamurai.automaton.saas.client.core.navigation.screen

public interface BreadcrumbsScreen {

    /** Текст имени экрана для хлебных крошек. */
    public suspend fun breadcrumbName(): String
}
