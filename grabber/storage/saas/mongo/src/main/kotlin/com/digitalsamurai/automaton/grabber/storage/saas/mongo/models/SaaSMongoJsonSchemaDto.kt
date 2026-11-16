package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoJsonSchemaDto : SaaSMongoSchemaDto {

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.representation.JsonSchema.ArrayValue")
    data class ArrayValueDto(
        val items: SaaSMongoSchemaValueDto,
    ) : SaaSMongoJsonSchemaDto, SaaSMongoSchemaValueDto

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.representation.JsonSchema.ObjectValue")
    data class ObjectValueDto(
        val properties: Map<String, SaaSMongoSchemaValueDto> = emptyMap(),
        val required: Set<String> = emptySet(),
    ) : SaaSMongoJsonSchemaDto, SaaSMongoSchemaValueDto
}

internal fun SaaSMongoJsonSchemaDto.toDomain(): JsonSchema = when (this) {
    is SaaSMongoJsonSchemaDto.ArrayValueDto -> JsonSchema.ArrayValue(items = items.toDomain())
    is SaaSMongoJsonSchemaDto.ObjectValueDto -> JsonSchema.ObjectValue(
        properties = properties.mapValues { (_, value) -> value.toDomain() },
        required = required,
    )
}

internal fun JsonSchema.toDto(): SaaSMongoJsonSchemaDto = when (this) {
    is JsonSchema.ArrayValue -> SaaSMongoJsonSchemaDto.ArrayValueDto(items = items.toDto())
    is JsonSchema.ObjectValue -> SaaSMongoJsonSchemaDto.ObjectValueDto(
        properties = properties.mapValues { (_, value) -> value.toDto() },
        required = required,
    )
}