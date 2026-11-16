package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.XmlSchema
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoXmlSchemaDto : SaaSMongoSchemaDto

internal fun SaaSMongoXmlSchemaDto.toDomain(): XmlSchema {
    throw UnsupportedOperationException("XML schema mapping is not implemented")
}

internal fun XmlSchema.toDto(): SaaSMongoXmlSchemaDto {
    throw UnsupportedOperationException("XML schema mapping is not implemented")
}