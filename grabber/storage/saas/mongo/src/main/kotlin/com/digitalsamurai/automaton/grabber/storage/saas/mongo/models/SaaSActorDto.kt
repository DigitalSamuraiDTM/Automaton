package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface SaaSActorDto {

    val id: String

    @Serializable
    data class UserDto(
        override val id: String,
    ) : SaaSActorDto

    @Serializable
    data class IntegrationDto(
        override val id: String,
    ) : SaaSActorDto
}
