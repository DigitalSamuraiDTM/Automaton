package com.digitalsamurai.automaton.saas.client.transfer.server

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ServerResult<T>(
    @SerialName("code")
    val responseCode: Int,
    @SerialName("response")
    val response: T? = null,
    @SerialName("exception")
    val exception: ServerException? = null
) {
    @Serializable
    public data class ServerException(
        @SerialName("message")
        val message: String,
        @SerialName("stacktrace")
        val stacktrace: String? = null
    )
}