package com.digitalsamurai.automaton.grabber.representation.mocks

import java.util.UUID

/**
 * @param id можно передать свой собственный айди или будет сгенерирован случайны
 * @param responseId идентификатор сетевого запроса, которому будет принадлежать мок
 */
public data class AutomatonGrabberMock(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String?,
    val responseData: MockResponseData,
    val responseId: String,
)

public data class MockResponseData(
    val headers: Map<String, String> = emptyMap(),
    val body: MockResponseBody? = null,
)

public sealed interface MockResponseBody {

    public data class Json(
        val value: MockJsonValue,
    ) : MockResponseBody

    public data class Xml(
        val value: String,
    ) : MockResponseBody
}

public sealed interface MockJsonValue {

    public data class StringValue(val value: String) : MockJsonValue

    public data class IntegerValue(val value: Long) : MockJsonValue

    public data class LongValue(val value: Double) : MockJsonValue

    public data class BooleanValue(val value: Boolean) : MockJsonValue

    public data class ObjectValue(
        val properties: Map<String, MockJsonValue>,
    ) : MockJsonValue

    public data class ArrayValue(
        val items: List<MockJsonValue>,
    ) : MockJsonValue

    public data object NullValue : MockJsonValue
}
