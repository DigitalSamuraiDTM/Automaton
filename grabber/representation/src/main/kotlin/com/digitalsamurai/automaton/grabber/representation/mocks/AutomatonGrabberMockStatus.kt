package com.digitalsamurai.automaton.grabber.representation.mocks

import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus

public data class AutomatonGrabberMockStatus(
    val lifecycle: LifecycleStatus = LifecycleStatus.ACTIVE,
    val validation: AutomatonGrabberMockValidationStatus = AutomatonGrabberMockValidationStatus.VALID,
)

public enum class AutomatonGrabberMockValidationStatus {
    VALID,
    REQUIRES_VALIDATION,
    INVALID,
}

