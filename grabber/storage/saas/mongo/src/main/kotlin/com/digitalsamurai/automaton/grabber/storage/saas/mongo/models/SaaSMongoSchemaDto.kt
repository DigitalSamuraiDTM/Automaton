package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoSchemaDto

@Serializable
internal sealed interface SaaSMongoSchemaValueDto : SaaSMongoSchemaDto {

    @Serializable
    data object StringValueDto : SaaSMongoSchemaValueDto

    @Serializable
    data object IntegerValueDto : SaaSMongoSchemaValueDto

    @Serializable
    data object NumberValueDto : SaaSMongoSchemaValueDto

    @Serializable
    data object BooleanValueDto : SaaSMongoSchemaValueDto
}

internal fun SaaSMongoSchemaValueDto.toDomain(): SchemaValue = when (this) {
    SaaSMongoSchemaValueDto.StringValueDto -> SchemaValue.StringValue
    SaaSMongoSchemaValueDto.IntegerValueDto -> SchemaValue.IntegerValue
    SaaSMongoSchemaValueDto.NumberValueDto -> SchemaValue.NumberValue
    SaaSMongoSchemaValueDto.BooleanValueDto -> SchemaValue.BooleanValue
    is SaaSMongoJsonSchemaDto.ArrayValueDto -> JsonSchema.ArrayValue(items = items.toDomain())
    is SaaSMongoJsonSchemaDto.ObjectValueDto -> JsonSchema.ObjectValue(
        properties = properties.mapValues { (_, value) -> value.toDomain() },
        required = required,
    )
}

internal fun SchemaValue.toDto(): SaaSMongoSchemaValueDto = when (this) {
    SchemaValue.StringValue -> SaaSMongoSchemaValueDto.StringValueDto
    SchemaValue.IntegerValue -> SaaSMongoSchemaValueDto.IntegerValueDto
    SchemaValue.NumberValue -> SaaSMongoSchemaValueDto.NumberValueDto
    SchemaValue.BooleanValue -> SaaSMongoSchemaValueDto.BooleanValueDto
    is JsonSchema.ArrayValue -> SaaSMongoJsonSchemaDto.ArrayValueDto(items = items.toDto())
    is JsonSchema.ObjectValue -> SaaSMongoJsonSchemaDto.ObjectValueDto(
        properties = properties.mapValues { (_, value) -> value.toDto() },
        required = required,
    )
}