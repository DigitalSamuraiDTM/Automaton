package com.digitalsamurai.automaton.grabber.representation

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey

public abstract class AutomatonGrabberException(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {

    public data class ResponseNotFound(
        val mockId: String,
        val responseId: String,
        val details: List<String>,
    ) : AutomatonGrabberException(
        message = "Response '$responseId' was not found for mock '$mockId'",
    )

    public data class MockNotFound(
        val mockId: String,
        val responseId: String,
    ) : AutomatonGrabberException(
        message = "Mock '$mockId' linked to response '$responseId' was not found",
    )

    public data class InvalidResponse(
        val mockId: String,
        val responseId: String,
        val details: List<String>,
    ) : AutomatonGrabberException(
        message = "Mock '$mockId' does not match response '$responseId'",
    )

    public data class ResponseConcurrentModification(
        val mockId: String,
        val responseId: String,
    ) : AutomatonGrabberException(
        message = "Response '$responseId' was changed or deleted while modifying mock '$mockId'",
    )

    public data class MockConcurrentModification(
        val mockId: String,
        val responseId: String,
    ) : AutomatonGrabberException(
        message = "Mock '$mockId' was changed or deleted while updating it",
    )
}

public sealed class AutomatonGrabberGetApiException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class Storage(cause: Throwable) : AutomatonGrabberGetApiException(
        message = "Unable to read the API from storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberSyncException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public data class Conflict(
        val node: AutomatonGrabberNodeKey,
        val expectedVersion: Long?,
        val reason: String?,
    ) : AutomatonGrabberSyncException(message = reason)

    public class Storage(cause: Throwable) : AutomatonGrabberSyncException(
        message = "Unable to synchronize the API in storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberAddMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class DuplicateId(
        val mockId: String,
        cause: Throwable? = null,
    ) : AutomatonGrabberAddMockException(
        message = "Mock identifier '$mockId' already exists",
        cause = cause,
    )

    public class Storage(cause: Throwable) : AutomatonGrabberAddMockException(
        message = "Unable to add the mock to storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberUpdateMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class Storage(cause: Throwable) : AutomatonGrabberUpdateMockException(
        message = "Unable to update the mock in storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeactivateMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class Storage(cause: Throwable) : AutomatonGrabberDeactivateMockException(
        message = "Unable to deactivate the mock in storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeleteMockException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public data class UsedInTests(
        val mockId: String,
    ) : AutomatonGrabberDeleteMockException(
        message = "Mock '$mockId' is used by Automaton Creator tests",
    )

    public class Storage(cause: Throwable) : AutomatonGrabberDeleteMockException(
        message = "Unable to delete the mock from storage",
        cause = cause,
    )
}
