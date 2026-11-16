package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.PathSchema
import kotlinx.serialization.Serializable

@Serializable
internal data class SaaSMongoPathSchemaDto(
    val parameters: Map<String, SaaSMongoSchemaValueDto> = emptyMap(),
) : SaaSMongoSchemaDto

internal fun SaaSMongoPathSchemaDto.toDomain(): PathSchema {
    return PathSchema(parameters = parameters.mapValues { (_, value) -> value.toDomain() })
}

internal fun PathSchema.toDto(): SaaSMongoPathSchemaDto {
    return SaaSMongoPathSchemaDto(parameters = parameters.mapValues { (_, value) -> value.toDto() })
}