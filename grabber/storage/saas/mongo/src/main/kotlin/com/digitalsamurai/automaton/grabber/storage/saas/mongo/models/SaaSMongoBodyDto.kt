package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSMongoBodyDto {

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.representation.Body.Json")
    data class JsonDto(
        val schema: SaaSMongoJsonSchemaDto,
    ) : SaaSMongoBodyDto

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.representation.Body.Xml")
    data class XmlDto(
        val schema: SaaSMongoXmlSchemaDto,
    ) : SaaSMongoBodyDto
}

internal fun SaaSMongoBodyDto.toDomain(): Body = when (this) {
    is SaaSMongoBodyDto.JsonDto -> Body.Json(schema = schema.toDomain())
    is SaaSMongoBodyDto.XmlDto -> Body.Xml(schema = schema.toDomain())
}

internal fun Body.toDto(): SaaSMongoBodyDto = when (this) {
    is Body.Json -> SaaSMongoBodyDto.JsonDto(schema = schema.toDto())
    is Body.Xml -> SaaSMongoBodyDto.XmlDto(schema = schema.toDto())
}