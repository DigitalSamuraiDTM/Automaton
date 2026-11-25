package com.digitalsamurai.automaton.saas.contracts

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ApiDiffDto(
    val changes: List<NodeChangeDto>,
)

@Serializable
public data class NodeChangeDto(
    val node: NodeKeyDto,
    val type: NodeChangeTypeDto,
    val changedFields: Set<String> = emptySet(),
)

@Serializable
public sealed interface NodeKeyDto {

    @Serializable
    @SerialName("server")
    public data class Server(
        val url: String,
    ) : NodeKeyDto

    @Serializable
    @SerialName("httpRequest")
    public data class HttpRequest(
        val serverUrl: String,
        val method: HttpMethodDto,
        val path: String,
    ) : NodeKeyDto

    @Serializable
    @SerialName("response")
    public data class Response(
        val serverUrl: String,
        val requestType: HttpMethodDto,
        val path: String,
        val statusCode: Int,
    ) : NodeKeyDto
}

@Serializable
public enum class NodeChangeTypeDto {
    ADDED,
    UPDATED,
    REMOVED,
}
