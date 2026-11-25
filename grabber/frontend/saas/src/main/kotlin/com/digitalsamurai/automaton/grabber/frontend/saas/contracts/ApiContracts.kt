package com.digitalsamurai.automaton.saas.contracts

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class ApiTreeDto(
    val info: ApiInfoDto,
    val servers: List<ServerDto>,
)

@Serializable
public data class ApiInfoDto(
    val name: String,
    val description: String? = null,
)

@Serializable
public data class ServerDto(
    val name: String,
    val url: String,
    val requests: List<HttpRequestDto> = emptyList(),
    val status: LifecycleStatusDto = LifecycleStatusDto.ACTIVE,
)

@Serializable
public data class HttpRequestDto(
    val path: String,
    val pathParameters: PathSchemaDto = PathSchemaDto(),
    val type: HttpMethodDto,
    val description: String? = null,
    val requestData: RequestDataDto = RequestDataDto(),
    val responseData: Map<Int, ResponseDto> = emptyMap(),
    val status: LifecycleStatusDto = LifecycleStatusDto.ACTIVE,
)

@Serializable
public data class RequestDataDto(
    val headers: List<HeaderDto> = emptyList(),
    val queryParameters: QuerySchemaDto = QuerySchemaDto(),
    val body: BodyDto? = null,
)

@Serializable
public data class ResponseDto(
    val description: String? = null,
    val headers: List<HeaderDto> = emptyList(),
    val body: BodyDto? = null,
    val id: String? = null,
)

@Serializable
public data class HeaderDto(
    val name: String,
    val optional: Boolean = false,
)

@Serializable
public data class PathSchemaDto(
    val parameters: Map<String, SchemaValueDto> = emptyMap(),
)

@Serializable
public data class QuerySchemaDto(
    val parameters: Map<String, SchemaValueDto> = emptyMap(),
    val required: Set<String> = emptySet(),
)

@Serializable
public sealed interface BodyDto {

    @Serializable
    @SerialName("json")
    public data class Json(
        val schema: JsonSchemaDto,
    ) : BodyDto

    @Serializable
    @SerialName("xml")
    public data object Xml : BodyDto
}

@Serializable
public sealed interface SchemaValueDto {

    @Serializable
    @SerialName("string")
    public data object StringValue : SchemaValueDto

    @Serializable
    @SerialName("integer")
    public data object IntegerValue : SchemaValueDto

    @Serializable
    @SerialName("number")
    public data object NumberValue : SchemaValueDto

    @Serializable
    @SerialName("boolean")
    public data object BooleanValue : SchemaValueDto
}

@Serializable
public sealed interface JsonSchemaDto : SchemaValueDto {

    @Serializable
    @SerialName("array")
    public data class ArrayValue(
        val items: SchemaValueDto,
    ) : JsonSchemaDto

    @Serializable
    @SerialName("object")
    public data class ObjectValue(
        val properties: Map<String, SchemaValueDto> = emptyMap(),
        val required: Set<String> = emptySet(),
    ) : JsonSchemaDto
}

@Serializable
public enum class HttpMethodDto {
    GET,
    POST,
    PUT,
    PATCH,
    DELETE,
    HEAD,
    OPTIONS,
    TRACE,
}

@Serializable
public enum class LifecycleStatusDto {
    ACTIVE,
    INACTIVE,
}
