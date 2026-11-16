package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoMockJsonValueDto {

    @Serializable
    data class StringValueDto(val value: String) : SaaSMongoMockJsonValueDto

    @Serializable
    data class IntegerValueDto(val value: Long) : SaaSMongoMockJsonValueDto

    @Serializable
    data class LongValueDto(val value: Double) : SaaSMongoMockJsonValueDto

    @Serializable
    data class BooleanValueDto(val value: Boolean) : SaaSMongoMockJsonValueDto

    @Serializable
    data class ObjectValueDto(
        val properties: Map<String, SaaSMongoMockJsonValueDto>,
    ) : SaaSMongoMockJsonValueDto

    @Serializable
    data class ArrayValueDto(
        val items: List<SaaSMongoMockJsonValueDto>,
    ) : SaaSMongoMockJsonValueDto

    @Serializable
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
