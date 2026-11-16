package com.digitalsamurai.automaton.grabber.representation

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey

public abstract class AutomatonGrabberException(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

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

    public data class ResponseNotFound(
        val mockId: String,
        val responseId: String,
        val details: List<String>,
    ) : AutomatonGrabberAddMockException(
        message = "Response '$responseId' was not found for mock '$mockId'",
    )

    public data class InvalidResponse(
        val mockId: String,
        val responseId: String,
        val details: List<String>,
    ) : AutomatonGrabberAddMockException(
        message = "Mock '$mockId' does not match response '$responseId'",
    )

    public class DuplicateId(
        val mockId: String,
        cause: Throwable? = null,
    ) : AutomatonGrabberAddMockException(
        message = "Mock identifier '$mockId' already exists",
        cause = cause,
    )

    public data class ResponseConcurrentModification(
        val mockId: String,
        val responseId: String,
    ) : AutomatonGrabberAddMockException(
        message = "Response '$responseId' was changed or deleted while adding mock '$mockId'",
    )

    public class Storage(cause: Throwable) : AutomatonGrabberAddMockException(
        message = "Unable to add the mock to storage",
        cause = cause,
    )
}
