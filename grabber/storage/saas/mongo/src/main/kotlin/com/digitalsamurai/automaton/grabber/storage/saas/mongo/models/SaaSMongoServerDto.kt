package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
@SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoServerDto")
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
