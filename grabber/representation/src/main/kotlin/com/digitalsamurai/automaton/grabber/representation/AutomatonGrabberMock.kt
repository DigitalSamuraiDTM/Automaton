package com.digitalsamurai.automaton.grabber.representation

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * @param id можно передать свой собственный айди или будет сгенерирован случайны
 * @param responseId идентификатор сетевого запроса, которому будет принадлежать мок
 */
@Serializable
public data class AutomatonGrabberMock(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String?,
    val responseData: MockResponseData,
    val responseId: String,
)

@Serializable
public data class MockResponseData(
    val headers: Map<String, String> = emptyMap(),
    val body: MockResponseBody? = null,
)

@Serializable
public sealed interface MockResponseBody {

    @Serializable
    public data class Json(
        val value: MockJsonValue,
    ) : MockResponseBody

    @Serializable
    public data class Xml(
        val value: String,
    ) : MockResponseBody
}

@Serializable
public sealed interface MockJsonValue {

    @Serializable
    public data class StringValue(val value: String) : MockJsonValue

    @Serializable
    public data class IntegerValue(val value: Long) : MockJsonValue

    @Serializable
    public data class NumberValue(val value: Double) : MockJsonValue

    @Serializable
    public data class BooleanValue(val value: Boolean) : MockJsonValue

    @Serializable
    public data class ObjectValue(
        val properties: Map<String, MockJsonValue>,
    ) : MockJsonValue

    @Serializable
    public data class ArrayValue(
        val items: List<MockJsonValue>,
    ) : MockJsonValue

    @Serializable
    public data object NullValue : MockJsonValue
}
