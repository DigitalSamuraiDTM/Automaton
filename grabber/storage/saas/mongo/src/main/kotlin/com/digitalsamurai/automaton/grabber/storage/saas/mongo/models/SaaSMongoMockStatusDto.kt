package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus
import kotlinx.serialization.Serializable

@Serializable
internal data class SaaSMongoMockStatusDto(
    val lifecycle: SaaSMongoMockLifecycleStatusDto,
    val validation: SaaSMongoMockValidationStatusDto,
)

@Serializable
internal enum class SaaSMongoMockLifecycleStatusDto {
    ACTIVE,
    INACTIVE,
}

@Serializable
internal enum class SaaSMongoMockValidationStatusDto {
    VALID,
    REQUIRES_VALIDATION,
    INVALID,
}

/**
 * Converts stored mock statuses into their domain representation.
 *
 * @return domain mock statuses.
 */
internal fun SaaSMongoMockStatusDto.toDomain(): AutomatonGrabberMockStatus {
    return AutomatonGrabberMockStatus(
        lifecycle = when (lifecycle) {
            SaaSMongoMockLifecycleStatusDto.ACTIVE -> AutomatonGrabberMockLifecycleStatus.ACTIVE
            SaaSMongoMockLifecycleStatusDto.INACTIVE -> AutomatonGrabberMockLifecycleStatus.INACTIVE
        },
        validation = when (validation) {
            SaaSMongoMockValidationStatusDto.VALID -> AutomatonGrabberMockValidationStatus.VALID
            SaaSMongoMockValidationStatusDto.REQUIRES_VALIDATION ->
                AutomatonGrabberMockValidationStatus.REQUIRES_VALIDATION
            SaaSMongoMockValidationStatusDto.INVALID -> AutomatonGrabberMockValidationStatus.INVALID
        },
    )
}

/**
 * Converts domain mock statuses into their storage representation.
 *
 * @return serializable mock status DTO.
 */
internal fun AutomatonGrabberMockStatus.toDto(): SaaSMongoMockStatusDto {
    return SaaSMongoMockStatusDto(
        lifecycle = lifecycle.toDto(),
        validation = when (validation) {
            AutomatonGrabberMockValidationStatus.VALID -> SaaSMongoMockValidationStatusDto.VALID
            AutomatonGrabberMockValidationStatus.REQUIRES_VALIDATION ->
                SaaSMongoMockValidationStatusDto.REQUIRES_VALIDATION
            AutomatonGrabberMockValidationStatus.INVALID -> SaaSMongoMockValidationStatusDto.INVALID
        },
    )
}

/**
 * Converts a domain lifecycle status into its storage representation.
 *
 * @return serializable lifecycle status DTO.
 */
internal fun AutomatonGrabberMockLifecycleStatus.toDto(): SaaSMongoMockLifecycleStatusDto {
    return when (this) {
        AutomatonGrabberMockLifecycleStatus.ACTIVE -> SaaSMongoMockLifecycleStatusDto.ACTIVE
        AutomatonGrabberMockLifecycleStatus.INACTIVE -> SaaSMongoMockLifecycleStatusDto.INACTIVE
    }
}
