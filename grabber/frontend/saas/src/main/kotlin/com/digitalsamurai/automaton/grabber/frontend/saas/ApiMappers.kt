package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.PathSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.QuerySchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue
import com.digitalsamurai.automaton.saas.contracts.ApiInfoDto
import com.digitalsamurai.automaton.saas.contracts.ApiTreeDto
import com.digitalsamurai.automaton.saas.contracts.BodyDto
import com.digitalsamurai.automaton.saas.contracts.HeaderDto
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.HttpRequestDto
import com.digitalsamurai.automaton.saas.contracts.JsonSchemaDto
import com.digitalsamurai.automaton.saas.contracts.LifecycleStatusDto
import com.digitalsamurai.automaton.saas.contracts.PathSchemaDto
import com.digitalsamurai.automaton.saas.contracts.QuerySchemaDto
import com.digitalsamurai.automaton.saas.contracts.RequestDataDto
import com.digitalsamurai.automaton.saas.contracts.ResponseDto
import com.digitalsamurai.automaton.saas.contracts.SchemaValueDto
import com.digitalsamurai.automaton.saas.contracts.ServerDto

/**
 * Converts a domain API tree to its transport representation.
 *
 * @return serializable API tree.
 */
internal fun AutomatonGrabberParsedApi.toDto(): ApiTreeDto {
    return ApiTreeDto(
        info = ApiInfoDto(name = info.name, description = info.description),
        servers = servers.map { it.toDto() },
    )
}

/**
 * Converts a domain server to its transport representation.
 *
 * @return serializable server with HTTP requests.
 */
internal fun AutomatonGrabberParsedApi.Server.toDto(): ServerDto {
    return ServerDto(
        name = name,
        url = url,
        requests = requests.filterIsInstance<ParsedApiRequest.Http>().map { it.toDto() },
        status = LifecycleStatusDto.valueOf(status.name),
    )
}

/**
 * Converts a domain HTTP request to its transport representation.
 *
 * @return serializable HTTP request and response schemas.
 */
internal fun ParsedApiRequest.Http.toDto(): HttpRequestDto {
    return HttpRequestDto(
        path = path,
        pathParameters = PathSchemaDto(pathParameters.parameters.mapValues { it.value.toDto() }),
        type = HttpMethodDto.valueOf(type.name),
        description = description,
        requestData = requestData.toDto(),
        responseData = responseData.mapValues { it.value.toDto() },
        status = LifecycleStatusDto.valueOf(status.name),
    )
}

/**
 * Converts transport HTTP request data to the domain model.
 *
 * @return domain HTTP request.
 */
internal fun HttpRequestDto.toDomain(): ParsedApiRequest.Http {
    return ParsedApiRequest.Http(
        path = path,
        pathParameters = PathSchema(pathParameters.parameters.mapValues { it.value.toDomain() }),
        type = HttpRequestType.valueOf(type.name),
        description = description,
        requestData = requestData.toDomain(),
        responseData = responseData.mapValues { it.value.toDomain() },
        status = LifecycleStatus.valueOf(status.name),
    )
}

/**
 * Converts domain request data to its transport representation.
 *
 * @return serializable request data.
 */
private fun RequestData.toDto(): RequestDataDto {
    return RequestDataDto(
        headers = headers.map { HeaderDto(it.name, it.optional) },
        queryParameters = QuerySchemaDto(
            parameters = queryParameters.parameters.mapValues { it.value.toDto() },
            required = queryParameters.required,
        ),
        body = body?.toDto(),
    )
}

/**
 * Converts transport request data to the domain model.
 *
 * @return domain request data.
 */
private fun RequestDataDto.toDomain(): RequestData {
    return RequestData(
        headers = headers.map { Header(it.name, it.optional) },
        queryParameters = QuerySchema(
            parameters = queryParameters.parameters.mapValues { it.value.toDomain() },
            required = queryParameters.required,
        ),
        body = body?.toDomain(),
    )
}

/**
 * Converts a domain response schema to its transport representation.
 *
 * @return serializable response schema.
 */
private fun ResponseData.toDto(): ResponseDto {
    return ResponseDto(
        description = description,
        headers = headers.map { HeaderDto(it.name, it.optional) },
        body = body?.toDto(),
        id = id,
    )
}

/**
 * Converts a transport response schema to the domain model.
 *
 * @return domain response schema.
 */
private fun ResponseDto.toDomain(): ResponseData {
    return ResponseData(
        description = description,
        headers = headers.map { Header(it.name, it.optional) },
        body = body?.toDomain(),
        id = id,
    )
}

/**
 * Converts a domain body schema to its transport representation.
 *
 * @return serializable JSON or XML body schema.
 */
private fun Body.toDto(): BodyDto {
    return when (this) {
        is Body.Json -> BodyDto.Json(schema.toDto())
        is Body.Xml -> BodyDto.Xml
    }
}

/**
 * Converts a transport body schema to the domain model.
 *
 * @return domain body schema.
 */
private fun BodyDto.toDomain(): Body {
    return when (this) {
        is BodyDto.Json -> Body.Json(schema.toDomainJsonSchema())
        BodyDto.Xml -> throw IllegalArgumentException("XML body input is not supported by the current domain model")
    }
}

/**
 * Converts a domain JSON root schema to its transport representation.
 *
 * @return serializable JSON root schema.
 */
private fun JsonSchema.toDto(): JsonSchemaDto {
    return when (this) {
        is JsonSchema.ArrayValue -> JsonSchemaDto.ArrayValue(items.toDto())
        is JsonSchema.ObjectValue -> JsonSchemaDto.ObjectValue(
            properties = properties.mapValues { it.value.toDto() },
            required = required,
        )
    }
}

/**
 * Converts a domain schema value to its transport representation.
 *
 * @return serializable primitive or composite schema value.
 */
private fun SchemaValue.toDto(): SchemaValueDto {
    return when (this) {
        SchemaValue.StringValue -> SchemaValueDto.StringValue
        SchemaValue.IntegerValue -> SchemaValueDto.IntegerValue
        SchemaValue.NumberValue -> SchemaValueDto.NumberValue
        SchemaValue.BooleanValue -> SchemaValueDto.BooleanValue
        is JsonSchema.ArrayValue -> JsonSchemaDto.ArrayValue(items.toDto())
        is JsonSchema.ObjectValue -> JsonSchemaDto.ObjectValue(
            properties = properties.mapValues { it.value.toDto() },
            required = required,
        )
    }
}

/**
 * Converts a transport JSON root schema to the domain model.
 *
 * @return domain JSON root schema.
 */
private fun JsonSchemaDto.toDomainJsonSchema(): JsonSchema {
    return when (this) {
        is JsonSchemaDto.ArrayValue -> JsonSchema.ArrayValue(items.toDomain())
        is JsonSchemaDto.ObjectValue -> JsonSchema.ObjectValue(
            properties = properties.mapValues { it.value.toDomain() },
            required = required,
        )
    }
}

/**
 * Converts a transport schema value to the domain model.
 *
 * @return domain primitive or composite schema value.
 */
private fun SchemaValueDto.toDomain(): SchemaValue {
    return when (this) {
        SchemaValueDto.StringValue -> SchemaValue.StringValue
        SchemaValueDto.IntegerValue -> SchemaValue.IntegerValue
        SchemaValueDto.NumberValue -> SchemaValue.NumberValue
        SchemaValueDto.BooleanValue -> SchemaValue.BooleanValue
        is JsonSchemaDto.ArrayValue -> JsonSchema.ArrayValue(items.toDomain())
        is JsonSchemaDto.ObjectValue -> JsonSchema.ObjectValue(
            properties = properties.mapValues { it.value.toDomain() },
            required = required,
        )
    }
}
