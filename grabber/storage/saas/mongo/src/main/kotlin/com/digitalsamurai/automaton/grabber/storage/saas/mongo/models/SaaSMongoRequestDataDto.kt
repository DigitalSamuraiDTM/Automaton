package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import kotlinx.serialization.Serializable

@Serializable
internal data class SaaSMongoRequestDataDto(
    val headers: List<SaaSMongoHeaderDto> = emptyList(),
    val queryParameters: SaaSMongoQuerySchemaDto = SaaSMongoQuerySchemaDto(),
    val body: SaaSMongoBodyDto? = null,
)


/**
 * Converts domain request data into its storage representation.
 *
 * @return serializable request data DTO.
 */
internal fun RequestData.toDto(): SaaSMongoRequestDataDto {
    return SaaSMongoRequestDataDto(
        headers = headers.map { it.toDto() },
        queryParameters = queryParameters.toDto(),
        body = body?.toDto(),
    )
}

/**
 * Converts stored request data into its domain representation.
 *
 * @return domain request data.
 */
internal fun SaaSMongoRequestDataDto.toDomain(): RequestData {
    return RequestData(
        headers = headers.map { it.toDomain() },
        queryParameters = queryParameters.toDomain(),
        body = body?.toDomain(),
    )
}