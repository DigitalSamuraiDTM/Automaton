package com.digitalsamurai.automaton.saas.client.core.network.exceptions

public sealed class ServerHttpRequestException : Exception() {
    public abstract val requestName: String

    public data class BadResponseCode(
        val code: Int,
        val serverMessage: String?,
        override val requestName: String,
    ) : ServerHttpRequestException()

    public data class EmptyBody(
        override val requestName: String,
    ) : ServerHttpRequestException()
}
