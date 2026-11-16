package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
internal data class SaaSMongoNodeMetadataDto(
    val teamId: String,
    val management: SaaSManagementMetaDto,
    val createdBy: SaaSActorDto,
    @Serializable(with = InstantAsBsonDateTimeSerializer::class)
    val createdAt: Instant,
    val updatedBy: SaaSActorDto,
    @Serializable(with = InstantAsBsonDateTimeSerializer::class)
    val updatedAt: Instant,
    val version: Long,
    val sourceRevision: String?,
)
