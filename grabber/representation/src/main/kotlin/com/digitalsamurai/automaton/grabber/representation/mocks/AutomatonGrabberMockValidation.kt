package com.digitalsamurai.automaton.grabber.representation.mocks

import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue

/**
 * Validates concrete mock response values against the current response schema.
 *
 * @param responseData current response schema.
 * @return validation errors, or an empty list when the mock is valid.
 */
public fun AutomatonGrabberMock.validateAgainst(responseData: ResponseData): List<String> {
    val errors = mutableListOf<String>()
    responseData.headers.filterNot { it.optional }.forEach { header ->
        if (!this.responseData.headers.containsKey(header.name)) {
            errors += "Required response header '${header.name}' is missing"
        }
    }
    when (val schema = responseData.body) {
        null -> if (this.responseData.body != null) {
            errors += "Response body is not declared in the schema"
        }
        is Body.Json -> when (val body = this.responseData.body) {
            is MockResponseBody.Json -> errors += body.value.validateAgainst(schema.schema, "$")
            null -> errors += "Required JSON response body is missing"
            else -> errors += "Response body must be JSON"
        }
        is Body.Xml -> when (this.responseData.body) {
            is MockResponseBody.Xml -> Unit
            null -> errors += "Required XML response body is missing"
            else -> errors += "Response body must be XML"
        }
    }
    return errors
}

/**
 * Validates a JSON value recursively.
 *
 * @param schema expected value schema.
 * @param path current JSON path used in errors.
 * @return validation errors for this value and its children.
 */
private fun MockJsonValue.validateAgainst(schema: SchemaValue, path: String): List<String> {
    return when (schema) {
        SchemaValue.StringValue -> if (this is MockJsonValue.StringValue) emptyList() else typeError(path, "string")
        SchemaValue.IntegerValue -> if (this is MockJsonValue.IntegerValue) emptyList() else typeError(path, "integer")
        SchemaValue.NumberValue -> if (this is MockJsonValue.LongValue || this is MockJsonValue.IntegerValue) {
            emptyList()
        } else {
            typeError(path, "number")
        }
        SchemaValue.BooleanValue -> if (this is MockJsonValue.BooleanValue) emptyList() else typeError(path, "boolean")
        is JsonSchema.ObjectValue -> validateObject(schema, path)
        is JsonSchema.ArrayValue -> validateArray(schema, path)
    }
}

/**
 * Validates a JSON value against an object or array root schema.
 *
 * @param schema expected JSON root schema.
 * @param path current JSON path used in errors.
 * @return validation errors for this value and its children.
 */
private fun MockJsonValue.validateAgainst(schema: JsonSchema, path: String): List<String> {
    return when (schema) {
        is JsonSchema.ObjectValue -> validateObject(schema, path)
        is JsonSchema.ArrayValue -> validateArray(schema, path)
    }
}

/**
 * Validates an object, including required, unknown and nested properties.
 *
 * @param schema expected object schema.
 * @param path current JSON path.
 * @return object validation errors.
 */
private fun MockJsonValue.validateObject(schema: JsonSchema.ObjectValue, path: String): List<String> {
    if (this !is MockJsonValue.ObjectValue) {
        return typeError(path, "object")
    }
    val errors = mutableListOf<String>()
    schema.required.filterNot(properties::containsKey).forEach { name ->
        errors += "$path.$name: required property is missing"
    }
    (properties.keys - schema.properties.keys).forEach { name ->
        errors += "$path.$name: property is not declared in the schema"
    }
    properties.forEach { (name, value) ->
        schema.properties[name]?.let { valueSchema ->
            errors += value.validateAgainst(valueSchema, "$path.$name")
        }
    }
    return errors
}

/**
 * Validates every array item against the item schema.
 *
 * @param schema expected array schema.
 * @param path current JSON path.
 * @return array validation errors.
 */
private fun MockJsonValue.validateArray(schema: JsonSchema.ArrayValue, path: String): List<String> {
    if (this !is MockJsonValue.ArrayValue) {
        return typeError(path, "array")
    }
    return items.flatMapIndexed { index, value -> value.validateAgainst(schema.items, "$path[$index]") }
}

/**
 * Creates a consistent JSON type mismatch message.
 *
 * @param path current JSON path.
 * @param expected expected type name.
 * @return single type mismatch error.
 */
private fun MockJsonValue.typeError(path: String, expected: String): List<String> {
    return listOf("$path: expected $expected, actual ${this::class.simpleName}")
}
