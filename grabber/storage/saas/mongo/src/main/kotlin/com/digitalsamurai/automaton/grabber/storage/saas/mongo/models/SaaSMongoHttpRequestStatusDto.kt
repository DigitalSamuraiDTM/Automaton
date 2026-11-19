package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import kotlinx.serialization.Serializable

@Serializable
internal enum class SaaSMongoHttpRequestLifecycleStatusDto {
    ACTIVE,
    INACTIVE,
}

/**
 * Converts a stored lifecycle status into its domain representation.
 *
 * @return domain HTTP request lifecycle status.
 */
internal fun SaaSMongoHttpRequestLifecycleStatusDto.toDomain(): HttpRequestLifecycleStatus {
    return when (this) {
        SaaSMongoHttpRequestLifecycleStatusDto.ACTIVE -> HttpRequestLifecycleStatus.ACTIVE
        SaaSMongoHttpRequestLifecycleStatusDto.INACTIVE -> HttpRequestLifecycleStatus.INACTIVE
    }
}

/**
 * Converts a domain lifecycle status into its storage representation.
 *
 * @return serializable HTTP request lifecycle status.
 */
internal fun HttpRequestLifecycleStatus.toDto(): SaaSMongoHttpRequestLifecycleStatusDto {
    return when (this) {
        HttpRequestLifecycleStatus.ACTIVE -> SaaSMongoHttpRequestLifecycleStatusDto.ACTIVE
        HttpRequestLifecycleStatus.INACTIVE -> SaaSMongoHttpRequestLifecycleStatusDto.INACTIVE
    }
}
