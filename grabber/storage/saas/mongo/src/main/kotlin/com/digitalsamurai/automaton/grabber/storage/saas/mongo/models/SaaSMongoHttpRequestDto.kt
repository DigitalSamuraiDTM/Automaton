package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
@SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoHttpRequestDto")
internal data class SaaSMongoHttpRequestDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    @Contextual
    val serverId: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val path: String,
    val pathParameters: SaaSMongoPathSchemaDto,
    val type: SaaSMongoHttpRequestTypeDto,
    val description: String?,
    val requestData: SaaSMongoRequestDataDto,
) : SaaSMongoNodeDto {
    override val nodeType: String = "http_request"
}
