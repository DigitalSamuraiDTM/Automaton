package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoMockJsonValueDto {

    @Serializable
    @SerialName("string")
    data class StringValueDto(val value: String) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("int")
    data class IntegerValueDto(val value: Long) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("long")
    data class LongValueDto(val value: Double) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("boolean")
    data class BooleanValueDto(val value: Boolean) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("object")
    data class ObjectValueDto(
        val properties: Map<String, SaaSMongoMockJsonValueDto>,
    ) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("array")
    data class ArrayValueDto(
        val items: List<SaaSMongoMockJsonValueDto>,
    ) : SaaSMongoMockJsonValueDto

    @Serializable
    @SerialName("null")
    data object NullValueDto : SaaSMongoMockJsonValueDto
}

internal fun MockJsonValue.toDto(): SaaSMongoMockJsonValueDto = when (this) {
    is MockJsonValue.StringValue -> SaaSMongoMockJsonValueDto.StringValueDto(value)
    is MockJsonValue.IntegerValue -> SaaSMongoMockJsonValueDto.IntegerValueDto(value)
    is MockJsonValue.LongValue -> SaaSMongoMockJsonValueDto.LongValueDto(value)
    is MockJsonValue.BooleanValue -> SaaSMongoMockJsonValueDto.BooleanValueDto(value)
    is MockJsonValue.ObjectValue -> SaaSMongoMockJsonValueDto.ObjectValueDto(
        properties = properties.mapValues { (_, property) -> property.toDto() },
    )

    is MockJsonValue.ArrayValue -> SaaSMongoMockJsonValueDto.ArrayValueDto(
        items = items.map { it.toDto() },
    )

    MockJsonValue.NullValue -> SaaSMongoMockJsonValueDto.NullValueDto
}
