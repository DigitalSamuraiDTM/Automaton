package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoMockResponseBodyDto {

    @Serializable
    data class JsonDto(
        val value: SaaSMongoMockJsonValueDto,
    ) : SaaSMongoMockResponseBodyDto

    @Serializable
    data class XmlDto(
        val value: String,
    ) : SaaSMongoMockResponseBodyDto
}

internal fun MockResponseBody.toDto(): SaaSMongoMockResponseBodyDto = when (this) {
    is MockResponseBody.Json -> SaaSMongoMockResponseBodyDto.JsonDto(value = value.toDto())
    is MockResponseBody.Xml -> SaaSMongoMockResponseBodyDto.XmlDto(value = value)
}

/**
 * Converts a stored mock body into its domain representation.
 *
 * @return domain mock response body.
 */
internal fun SaaSMongoMockResponseBodyDto.toDomain(): MockResponseBody = when (this) {
    is SaaSMongoMockResponseBodyDto.JsonDto -> MockResponseBody.Json(value = value.toDomain())
    is SaaSMongoMockResponseBodyDto.XmlDto -> MockResponseBody.Xml(value = value)
}