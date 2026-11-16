package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
@SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoHttpResponseDto")
internal data class SaaSMongoHttpResponseDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    @Contextual
    val requestId: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val statusCode: Int,
    val description: String?,
    val headers: List<SaaSMongoHeaderDto>,
    val body: SaaSMongoBodyDto?,
) : SaaSMongoNodeDto {
    override val nodeType: String = "http_response"
}
