package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.ServerLifecycleStatus
import kotlinx.serialization.Serializable

@Serializable
internal enum class SaaSMongoServerLifecycleStatusDto {
    ACTIVE,
    INACTIVE,
}

/**
 * Converts a stored lifecycle status into its domain representation.
 *
 * @return domain server lifecycle status.
 */
internal fun SaaSMongoServerLifecycleStatusDto.toDomain(): ServerLifecycleStatus {
    return when (this) {
        SaaSMongoServerLifecycleStatusDto.ACTIVE -> ServerLifecycleStatus.ACTIVE
        SaaSMongoServerLifecycleStatusDto.INACTIVE -> ServerLifecycleStatus.INACTIVE
    }
}

/**
 * Converts a domain lifecycle status into its storage representation.
 *
 * @return serializable server lifecycle status DTO.
 */
internal fun ServerLifecycleStatus.toDto(): SaaSMongoServerLifecycleStatusDto {
    return when (this) {
        ServerLifecycleStatus.ACTIVE -> SaaSMongoServerLifecycleStatusDto.ACTIVE
        ServerLifecycleStatus.INACTIVE -> SaaSMongoServerLifecycleStatusDto.INACTIVE
    }
}
