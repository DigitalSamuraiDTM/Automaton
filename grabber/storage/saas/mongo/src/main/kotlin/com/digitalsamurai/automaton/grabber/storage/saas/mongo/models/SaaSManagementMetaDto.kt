package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSManagementMetaDto {

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSManagementMetaDto.ManualDto")
    data object ManualDto : SaaSManagementMetaDto

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSManagementMetaDto.IntegrationDto")
    data class IntegrationDto(
        val integrationId: String,
    ) : SaaSManagementMetaDto
}
