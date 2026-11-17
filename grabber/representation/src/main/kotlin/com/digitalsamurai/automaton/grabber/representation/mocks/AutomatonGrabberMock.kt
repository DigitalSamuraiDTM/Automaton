package com.digitalsamurai.automaton.grabber.representation.mocks

import java.util.UUID

/**
 * @param id при добавлении задаёт идентификатор нового мока, при обновлении — идентификатор существующего мока.
 * @param responseId при добавлении задаёт родительский ответ, при обновлении — текущий родительский ответ мока.
 * @param status жизненный статус и статус валидации, вычисляемые доменными политиками операций.
 */
public data class AutomatonGrabberMock(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String?,
    val responseData: MockResponseData,
    val responseId: String,
    val status: AutomatonGrabberMockStatus = AutomatonGrabberMockStatus(),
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
