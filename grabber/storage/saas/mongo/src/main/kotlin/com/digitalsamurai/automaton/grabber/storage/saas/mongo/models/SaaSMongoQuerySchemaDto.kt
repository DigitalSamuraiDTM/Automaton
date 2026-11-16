package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.QuerySchema
import kotlinx.serialization.Serializable

@Serializable
internal data class SaaSMongoQuerySchemaDto(
    val parameters: Map<String, SaaSMongoSchemaValueDto> = emptyMap(),
    val required: Set<String> = emptySet(),
) : SaaSMongoSchemaDto

internal fun SaaSMongoQuerySchemaDto.toDomain(): QuerySchema {
    return QuerySchema(
        parameters = parameters.mapValues { (_, value) -> value.toDomain() },
        required = required,
    )
}

internal fun QuerySchema.toDto(): SaaSMongoQuerySchemaDto {
    return SaaSMongoQuerySchemaDto(
        parameters = parameters.mapValues { (_, value) -> value.toDto() },
        required = required,
    )
}