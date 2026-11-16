package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import kotlinx.serialization.Serializable

@Serializable
internal data class SaaSMongoHeaderDto(
    val name: String,
    val optional: Boolean = false,
)

internal fun SaaSMongoHeaderDto.toDomain(): Header = Header(name = name, optional = optional)

internal fun Header.toDto(): SaaSMongoHeaderDto = SaaSMongoHeaderDto(name = name, optional = optional)

