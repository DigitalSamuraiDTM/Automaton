package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus
import kotlinx.serialization.Serializable

@Serializable
internal enum class SaaSMongoLifecycleStatusDto {
    ACTIVE,
    INACTIVE,
}

/**
 * Converts a stored lifecycle status into its domain representation.
 *
 * @return domain node lifecycle status.
 */
internal fun SaaSMongoLifecycleStatusDto.toDomain(): LifecycleStatus {
    return when (this) {
        SaaSMongoLifecycleStatusDto.ACTIVE -> LifecycleStatus.ACTIVE
        SaaSMongoLifecycleStatusDto.INACTIVE -> LifecycleStatus.INACTIVE
    }
}

/**
 * Converts a domain lifecycle status into its storage representation.
 *
 * @return serializable lifecycle status DTO.
 */
internal fun LifecycleStatus.toDto(): SaaSMongoLifecycleStatusDto {
    return when (this) {
        LifecycleStatus.ACTIVE -> SaaSMongoLifecycleStatusDto.ACTIVE
        LifecycleStatus.INACTIVE -> SaaSMongoLifecycleStatusDto.INACTIVE
    }
}
