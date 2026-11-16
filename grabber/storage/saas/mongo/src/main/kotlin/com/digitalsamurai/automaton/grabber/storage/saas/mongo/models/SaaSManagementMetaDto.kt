package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSManagementMetaDto {

    @Serializable
    data object ManualDto : SaaSManagementMetaDto

    @Serializable
    data class IntegrationDto(
        val integrationId: String,
    ) : SaaSManagementMetaDto
}
