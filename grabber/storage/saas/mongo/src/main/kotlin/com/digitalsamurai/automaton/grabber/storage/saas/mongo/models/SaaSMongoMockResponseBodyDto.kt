package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoMockResponseBodyDto {

    @Serializable
    @SerialName("json")
    data class JsonDto(
        val value: SaaSMongoMockJsonValueDto,
    ) : SaaSMongoMockResponseBodyDto

    @Serializable
    @SerialName("xml")
    data class XmlDto(
        val value: String,
    ) : SaaSMongoMockResponseBodyDto
}

internal fun MockResponseBody.toDto(): SaaSMongoMockResponseBodyDto = when (this) {
    is MockResponseBody.Json -> SaaSMongoMockResponseBodyDto.JsonDto(value = value.toDto())
    is MockResponseBody.Xml -> SaaSMongoMockResponseBodyDto.XmlDto(value = value)
}