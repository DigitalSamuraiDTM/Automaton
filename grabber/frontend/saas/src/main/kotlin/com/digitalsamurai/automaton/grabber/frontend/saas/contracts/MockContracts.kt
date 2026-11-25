package com.digitalsamurai.automaton.saas.contracts

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
public data class MockDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val responseData: MockResponseDataDto,
    val responseId: String,
    val version: Long,
    val status: MockStatusDto,
)

@Serializable
public data class MockResponseDataDto(
    val headers: Map<String, String> = emptyMap(),
    val body: MockResponseBodyDto? = null,
)

@Serializable
public sealed interface MockResponseBodyDto {

    @Serializable
    @SerialName("json")
    public data class Json(
        val value: JsonElement,
    ) : MockResponseBodyDto

    @Serializable
    @SerialName("xml")
    public data class Xml(
        val value: String,
    ) : MockResponseBodyDto
}

@Serializable
public data class MockStatusDto(
    val lifecycle: LifecycleStatusDto,
    val validation: MockValidationStatusDto,
)

@Serializable
public enum class MockValidationStatusDto {
    VALID,
    REQUIRES_VALIDATION,
    INVALID,
}
