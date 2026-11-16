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