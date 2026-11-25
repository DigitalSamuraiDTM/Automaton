package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.AddMockRequestDto
import com.digitalsamurai.automaton.grabber.frontend.saas.routes.mocks.UpdateMockRequestDto
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.UpdateMock
import com.digitalsamurai.automaton.saas.contracts.LifecycleStatusDto
import com.digitalsamurai.automaton.saas.contracts.MockDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseBodyDto
import com.digitalsamurai.automaton.saas.contracts.MockResponseDataDto
import com.digitalsamurai.automaton.saas.contracts.MockStatusDto
import com.digitalsamurai.automaton.saas.contracts.MockValidationStatusDto
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Converts a domain mock to its transport representation.
 *
 * @return serializable mock including its current version and status.
 */
internal fun AutomatonGrabberMock.toDto(): MockDto {
    return MockDto(
        id = id,
        name = name,
        description = description,
        responseData = responseData.toDto(),
        responseId = responseId,
        version = version,
        status = MockStatusDto(
            lifecycle = LifecycleStatusDto.valueOf(status.lifecycle.name),
            validation = MockValidationStatusDto.valueOf(status.validation.name),
        ),
    )
}

/**
 * Converts mock creation data to a domain command.
 *
 * @return domain creation command with a generated id when none was supplied.
 */
internal fun AddMockRequestDto.toDomain(): AddMock {
    val domainResponseData = responseData.toDomain()
    val requestedId = id
    return if (requestedId == null) {
        AddMock(
            name = name,
            description = description,
            responseData = domainResponseData,
            responseId = responseId,
        )
    } else {
        AddMock(
            id = requestedId,
            name = name,
            description = description,
            responseData = domainResponseData,
            responseId = responseId,
        )
    }
}

/**
 * Converts mock update data to a domain command.
 *
 * @param mockId identifier of the existing mock.
 * @return domain update command.
 */
internal fun UpdateMockRequestDto.toDomain(mockId: String): UpdateMock {
    return UpdateMock(
        mockId = mockId,
        responseId = responseId,
        version = version,
        name = name,
        description = description,
        responseData = responseData.toDomain(),
    )
}

/**
 * Converts domain mock response data to its transport representation.
 *
 * @return serializable response data.
 */
private fun MockResponseData.toDto(): MockResponseDataDto {
    return MockResponseDataDto(
        headers = headers,
        body = body?.toDto(),
    )
}

/**
 * Converts transport mock response data to the domain model.
 *
 * @return domain response data.
 */
private fun MockResponseDataDto.toDomain(): MockResponseData {
    return MockResponseData(
        headers = headers,
        body = body?.toDomain(),
    )
}

/**
 * Converts a domain mock body to its transport representation.
 *
 * @return serializable JSON or XML mock body.
 */
private fun MockResponseBody.toDto(): MockResponseBodyDto {
    return when (this) {
        is MockResponseBody.Json -> MockResponseBodyDto.Json(value.toJsonElement())
        is MockResponseBody.Xml -> MockResponseBodyDto.Xml(value)
    }
}

/**
 * Converts a transport mock body to the domain model.
 *
 * @return domain JSON or XML mock body.
 */
private fun MockResponseBodyDto.toDomain(): MockResponseBody {
    return when (this) {
        is MockResponseBodyDto.Json -> MockResponseBody.Json(value.toDomainJsonValue())
        is MockResponseBodyDto.Xml -> MockResponseBody.Xml(value)
    }
}

/**
 * Converts a domain JSON value to a kotlinx JSON tree.
 *
 * @return transport JSON value.
 */
private fun MockJsonValue.toJsonElement(): JsonElement {
    return when (this) {
        is MockJsonValue.StringValue -> JsonPrimitive(value)
        is MockJsonValue.IntegerValue -> JsonPrimitive(value)
        is MockJsonValue.LongValue -> JsonPrimitive(value)
        is MockJsonValue.BooleanValue -> JsonPrimitive(value)
        is MockJsonValue.ObjectValue -> buildJsonObject {
            properties.forEach { (name, property) -> put(name, property.toJsonElement()) }
        }
        is MockJsonValue.ArrayValue -> buildJsonArray {
            items.forEach { add(it.toJsonElement()) }
        }
        MockJsonValue.NullValue -> JsonNull
    }
}

/**
 * Converts a kotlinx JSON tree to a domain JSON value.
 *
 * @return domain JSON value.
 */
private fun JsonElement.toDomainJsonValue(): MockJsonValue {
    return when (this) {
        JsonNull -> MockJsonValue.NullValue
        is JsonObject -> MockJsonValue.ObjectValue(mapValues { it.value.toDomainJsonValue() })
        is JsonArray -> MockJsonValue.ArrayValue(map { it.toDomainJsonValue() })
        is JsonPrimitive -> toDomainPrimitive()
    }
}

/**
 * Converts a JSON primitive without losing string, integer, number or boolean semantics.
 *
 * @return corresponding domain JSON primitive.
 */
private fun JsonPrimitive.toDomainPrimitive(): MockJsonValue {
    if (isString) return MockJsonValue.StringValue(content)
    booleanOrNull?.let { return MockJsonValue.BooleanValue(it) }
    longOrNull?.let { return MockJsonValue.IntegerValue(it) }
    doubleOrNull?.let { return MockJsonValue.LongValue(it) }
    throw IllegalArgumentException("Unsupported JSON primitive '$content'")
}
