package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
@SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoMockDto")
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
    val body: SaaSMongoMockResponseBodyDto?,
) : SaaSMongoNodeDto {
    override val nodeType: String = "mock"
}
