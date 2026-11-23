package com.digitalsamurai.automaton.grabber.representation

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType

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

    public data class ServerNotFound(
        val serverUrl: String,
    ) : AutomatonGrabberException(
        message = "Server '$serverUrl' was not found",
    )

    public data class HttpRequestNotFound(
        val serverUrl: String,
        val path: String,
        val type: HttpRequestType,
    ) : AutomatonGrabberException(
        message = "HTTP $type request '$path' was not found on server '$serverUrl'",
    )

    public data class TeamAccessDenied(
        val serverUrl: String,
    ) : AutomatonGrabberException(
        message = "Only the team that owns server '$serverUrl' can manually manage it",
    )

    public data class UserActorRequired(
        val serverUrl: String,
    ) : AutomatonGrabberException(
        message = "Only a user can manually manage server '$serverUrl'",
    )

    public data class ServerManagedByIntegration(
        val serverUrl: String,
    ) : AutomatonGrabberException(
        message = "Server '$serverUrl' and its tree cannot be managed manually while API-managed",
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

    public data class ServerConcurrentModification(
        val serverUrl: String,
    ) : AutomatonGrabberException(
        message = "Server '$serverUrl' was changed or deleted while modifying its HTTP request tree",
    )

    public data class HttpRequestConcurrentModification(
        val serverUrl: String,
        val path: String,
        val type: HttpRequestType,
    ) : AutomatonGrabberException(
        message = "HTTP $type request '$path' or its children changed during the operation on server '$serverUrl'",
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

public sealed class AutomatonGrabberAddServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class DuplicateServer(
        val url: String,
        cause: Throwable? = null,
    ) : AutomatonGrabberAddServerException(
        message = "Server '$url' already exists in the current team",
        cause = cause,
    )

    public class Storage(cause: Throwable) : AutomatonGrabberAddServerException(
        message = "Unable to add the server to storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeleteServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public data class HasRequests(
        val url: String,
    ) : AutomatonGrabberDeleteServerException(
        message = "Server '$url' cannot be deleted while HTTP requests depend on it",
    )

    public class Storage(cause: Throwable) : AutomatonGrabberDeleteServerException(
        message = "Unable to delete the server from storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeactivateServerException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class Storage(cause: Throwable) : AutomatonGrabberDeactivateServerException(
        message = "Unable to deactivate the server in storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberAddHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class DuplicateRequest(
        val serverUrl: String,
        val path: String,
        val type: HttpRequestType,
        cause: Throwable? = null,
    ) : AutomatonGrabberAddHttpRequestException(
        message = "HTTP $type request '$path' already exists on server '$serverUrl'",
        cause = cause,
    )

    public class Storage(cause: Throwable) : AutomatonGrabberAddHttpRequestException(
        message = "Unable to add the HTTP request to storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberUpdateHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public data class ResponseHasMocks(
        val serverUrl: String,
        val path: String,
        val type: HttpRequestType,
        val statusCode: Int,
    ) : AutomatonGrabberUpdateHttpRequestException(
        message = "Response '$statusCode' of HTTP $type request '$path' on server '$serverUrl' " +
            "cannot be removed while mocks depend on it",
    )

    public class Storage(cause: Throwable) : AutomatonGrabberUpdateHttpRequestException(
        message = "Unable to update the HTTP request in storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeleteHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public data class HasMocks(
        val serverUrl: String,
        val path: String,
        val type: HttpRequestType,
    ) : AutomatonGrabberDeleteHttpRequestException(
        message = "HTTP $type request '$path' on server '$serverUrl' cannot be deleted while mocks depend on it",
    )

    public class Storage(cause: Throwable) : AutomatonGrabberDeleteHttpRequestException(
        message = "Unable to delete the HTTP request from storage",
        cause = cause,
    )
}

public sealed class AutomatonGrabberDeactivateHttpRequestException(
    message: String? = null,
    cause: Throwable? = null,
) : AutomatonGrabberException(message, cause) {

    public class Storage(cause: Throwable) : AutomatonGrabberDeactivateHttpRequestException(
        message = "Unable to deactivate the HTTP request in storage",
        cause = cause,
    )
}
