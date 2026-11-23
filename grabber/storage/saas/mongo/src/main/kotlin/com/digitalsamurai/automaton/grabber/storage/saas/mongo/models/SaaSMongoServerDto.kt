package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
internal data class SaaSMongoServerDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val name: String,
    val url: String,
    val status: SaaSMongoServerLifecycleStatusDto = SaaSMongoServerLifecycleStatusDto.ACTIVE,
) : SaaSMongoNodeDto {
    override val nodeType: String = "server"
}
