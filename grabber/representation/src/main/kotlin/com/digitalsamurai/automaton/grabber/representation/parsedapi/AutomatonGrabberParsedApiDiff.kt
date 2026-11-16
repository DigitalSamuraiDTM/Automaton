package com.digitalsamurai.automaton.grabber.representation.parsedapi

import kotlinx.serialization.Serializable

public data class AutomatonGrabberParsedApiDiff(
    val changes: List<AutomatonGrabberNodeChange>,
)

public data class AutomatonGrabberNodeChange(
    val node: AutomatonGrabberNodeKey,
    val type: Type,
    val changedFields: Set<String> = emptySet(),
) {

    public enum class Type {
        ADDED,
        UPDATED,
        REMOVED,
    }
}

@Serializable
public sealed interface AutomatonGrabberNodeKey {

    @Serializable
    public data class Server(
        val url: String,
    ) : AutomatonGrabberNodeKey

    @Serializable
    public data class HttpRequest(
        val serverUrl: String,
        val type: HttpRequestType,
        val path: String,
    ) : AutomatonGrabberNodeKey

    @Serializable
    public data class Response(
        val serverUrl: String,
        val requestType: HttpRequestType,
        val path: String,
        val statusCode: Int,
    ) : AutomatonGrabberNodeKey
}

/**
 * Compares two API trees by business keys without depending on storage models.
 *
 * @param desired desired API state.
 * @return node changes required to transform this tree into the desired tree.
 */
public infix fun AutomatonGrabberParsedApi.compare(desired: AutomatonGrabberParsedApi): AutomatonGrabberParsedApiDiff {
    val changes = mutableListOf<AutomatonGrabberNodeChange>()
    val currentServers = servers.associateBy { it.url }
    desired.servers.forEach { desiredServer ->
        val currentServer = currentServers[desiredServer.url]
        if (currentServer == null) {
            changes += desiredServer.createChanges(AutomatonGrabberNodeChange.Type.ADDED)
        } else {
            val changedFields = buildSet {
                if (currentServer.name != desiredServer.name) add("name")
            }
            if (changedFields.isNotEmpty()) {
                changes += AutomatonGrabberNodeChange(
                    node = AutomatonGrabberNodeKey.Server(desiredServer.url),
                    type = AutomatonGrabberNodeChange.Type.UPDATED,
                    changedFields = changedFields,
                )
            }
            changes += currentServer.compareRequests(desiredServer)
        }
    }
    servers.forEach { currentServer ->
        if (desired.servers.none { it.url == currentServer.url }) {
            changes += currentServer.createChanges(AutomatonGrabberNodeChange.Type.REMOVED)
        }
    }
    return AutomatonGrabberParsedApiDiff(changes = changes)
}

/**
 * Compares requests and responses belonging to two matching servers.
 *
 * @param desired desired server state.
 * @return changes of all descendant nodes.
 */
private fun AutomatonGrabberParsedApi.Server.compareRequests(
    desired: AutomatonGrabberParsedApi.Server,
): List<AutomatonGrabberNodeChange> {
    val changes = mutableListOf<AutomatonGrabberNodeChange>()
    val currentRequests = requests.filterIsInstance<ParsedApiRequest.Http>()
        .associateBy { it.type to it.path }
    desired.requests.filterIsInstance<ParsedApiRequest.Http>().forEach { desiredRequest ->
        val requestKey = AutomatonGrabberNodeKey.HttpRequest(url, desiredRequest.type, desiredRequest.path)
        val currentRequest = currentRequests[desiredRequest.type to desiredRequest.path]
        if (currentRequest == null) {
            changes += desiredRequest.createChanges(url, AutomatonGrabberNodeChange.Type.ADDED)
            return@forEach
        }
        val changedFields = buildSet {
            if (currentRequest.pathParameters != desiredRequest.pathParameters) add("pathParameters")
            if (currentRequest.description != desiredRequest.description) add("description")
            if (currentRequest.requestData != desiredRequest.requestData) add("requestData")
        }
        if (changedFields.isNotEmpty()) {
            changes += AutomatonGrabberNodeChange(
                node = requestKey,
                type = AutomatonGrabberNodeChange.Type.UPDATED,
                changedFields = changedFields,
            )
        }
        changes += currentRequest.compareResponses(desiredRequest, url)
    }
    requests.filterIsInstance<ParsedApiRequest.Http>().forEach { currentRequest ->
        if (desired.requests.filterIsInstance<ParsedApiRequest.Http>()
                .none { it.type == currentRequest.type && it.path == currentRequest.path }
        ) {
            changes += currentRequest.createChanges(url, AutomatonGrabberNodeChange.Type.REMOVED)
        }
    }
    return changes
}

/**
 * Compares responses belonging to two matching HTTP requests.
 *
 * @param desired desired request state.
 * @param serverUrl parent server business key.
 * @return response additions, updates and removals.
 */
private fun ParsedApiRequest.Http.compareResponses(
    desired: ParsedApiRequest.Http,
    serverUrl: String,
): List<AutomatonGrabberNodeChange> {
    val changes = mutableListOf<AutomatonGrabberNodeChange>()
    desired.responseData.forEach { (statusCode, desiredResponse) ->
        val currentResponse = responseData[statusCode]
        val key = AutomatonGrabberNodeKey.Response(serverUrl, type, path, statusCode)
        if (currentResponse == null) {
            changes += AutomatonGrabberNodeChange(key, AutomatonGrabberNodeChange.Type.ADDED)
        } else {
            val changedFields = buildSet {
                if (currentResponse.description != desiredResponse.description) add("description")
                if (currentResponse.headers != desiredResponse.headers) add("headers")
                if (currentResponse.body != desiredResponse.body) add("body")
            }
            if (changedFields.isNotEmpty()) {
                changes += AutomatonGrabberNodeChange(
                    node = key,
                    type = AutomatonGrabberNodeChange.Type.UPDATED,
                    changedFields = changedFields,
                )
            }
        }
    }
    responseData.forEach { (statusCode, _) ->
        if (!desired.responseData.containsKey(statusCode)) {
            changes += AutomatonGrabberNodeChange(
                node = AutomatonGrabberNodeKey.Response(serverUrl, type, path, statusCode),
                type = AutomatonGrabberNodeChange.Type.REMOVED,
            )
        }
    }
    return changes
}

/**
 * Creates changes for a server and its complete subtree.
 *
 * @param type addition or removal.
 * @return changes ordered from the server to its responses.
 */
private fun AutomatonGrabberParsedApi.Server.createChanges(
    type: AutomatonGrabberNodeChange.Type,
): List<AutomatonGrabberNodeChange> {
    return listOf(
        AutomatonGrabberNodeChange(AutomatonGrabberNodeKey.Server(url), type),
    ) + requests.filterIsInstance<ParsedApiRequest.Http>().flatMap { it.createChanges(url, type) }
}

/**
 * Creates changes for a request and all its responses.
 *
 * @param serverUrl parent server business key.
 * @param type addition or removal.
 * @return changes ordered from the request to its responses.
 */
private fun ParsedApiRequest.Http.createChanges(
    serverUrl: String,
    type: AutomatonGrabberNodeChange.Type,
): List<AutomatonGrabberNodeChange> {
    return listOf(
        AutomatonGrabberNodeChange(
            node = AutomatonGrabberNodeKey.HttpRequest(serverUrl, this.type, path),
            type = type,
        ),
    ) + responseData.keys.map { statusCode ->
        AutomatonGrabberNodeChange(
            node = AutomatonGrabberNodeKey.Response(serverUrl, this.type, path, statusCode),
            type = type,
        )
    }
}
