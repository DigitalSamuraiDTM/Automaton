package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import com.digitalsamurai.automaton.grabber.representation.parsedapi.PathSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
internal sealed interface SaaSMongoNodeDto {

    val id: ObjectId
    val nodeType: String
    val metadata: SaaSMongoNodeMetadataDto
}

@Serializable
internal data class SaaSMongoServerDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val name: String,
    val url: String,
) : SaaSMongoNodeDto {
    override val nodeType: String = "server"
}

@Serializable
internal data class SaaSMongoHttpRequestDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    @Contextual
    val serverId: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val path: String,
    val pathParameters: PathSchema,
    val type: HttpRequestType,
    val description: String?,
    val requestData: RequestData,
) : SaaSMongoNodeDto {
    override val nodeType: String = "http_request"
}

@Serializable
internal data class SaaSMongoHttpResponseDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    @Contextual
    val requestId: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val statusCode: Int,
    val description: String?,
    val headers: List<Header>,
    val body: Body?,
) : SaaSMongoNodeDto {
    override val nodeType: String = "http_response"
}

@Serializable
internal data class SaaSMongoMockDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val mockId: String,
    val name: String,
    val description: String?,
    @Contextual
    val responseId: ObjectId,
    val headers: Map<String, String>,
    val body: MockResponseBody?,
) : SaaSMongoNodeDto {
    override val nodeType: String = "mock"
}

internal data class SaaSMongoTreeDto(
    val url: String,
    val nodes: List<SaaSMongoNodeDto>,
)
