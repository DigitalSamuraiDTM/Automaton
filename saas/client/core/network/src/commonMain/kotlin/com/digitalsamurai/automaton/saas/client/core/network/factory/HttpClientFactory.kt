package com.digitalsamurai.automaton.saas.client.core.network.factory

import io.ktor.client.HttpClient

internal expect fun createHttpClientFactory(): HttpClientFactory

internal interface HttpClientFactory {
    fun buildHttpClient(): HttpClient
}
