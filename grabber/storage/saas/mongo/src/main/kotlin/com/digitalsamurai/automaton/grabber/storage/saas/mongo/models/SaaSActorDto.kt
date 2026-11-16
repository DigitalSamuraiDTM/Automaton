package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSActorDto {

    val id: String

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorDto.UserDto")
    data class UserDto(
        override val id: String,
    ) : SaaSActorDto

    @Serializable
    @SerialName("com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorDto.IntegrationDto")
    data class IntegrationDto(
        override val id: String,
    ) : SaaSActorDto
}
