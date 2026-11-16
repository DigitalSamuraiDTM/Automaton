package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
internal sealed interface SaaSMongoNodeDto {

    val id: ObjectId
    val nodeType: String
    val metadata: SaaSMongoNodeMetadataDto
}
