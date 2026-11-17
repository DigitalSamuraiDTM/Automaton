package com.digitalsamurai.automaton.grabber.representation.mocks

public data class AutomatonGrabberMockStatus(
    val lifecycle: AutomatonGrabberMockLifecycleStatus = AutomatonGrabberMockLifecycleStatus.ACTIVE,
    val validation: AutomatonGrabberMockValidationStatus = AutomatonGrabberMockValidationStatus.VALID,
)

public enum class AutomatonGrabberMockLifecycleStatus {
    ACTIVE,
    INACTIVE,
}

public enum class AutomatonGrabberMockValidationStatus {
    VALID,
    REQUIRES_VALIDATION,
    INVALID,
}
