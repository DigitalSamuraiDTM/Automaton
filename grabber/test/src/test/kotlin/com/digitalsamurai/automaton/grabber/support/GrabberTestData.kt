package com.digitalsamurai.automaton.grabber.support

import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Header
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.PathSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue

internal const val TEST_SERVER_URL = "http://grabber.test"

/**
 * Creates a single-server desired API.
 *
 * @param requests requests included in the server tree.
 * @param serverName server display name.
 * @param serverUrl server business key.
 * @return desired API tree.
 */
internal fun testApi(
    vararg requests: ParsedApiRequest,
    serverName: String = "Test server",
    serverUrl: String = TEST_SERVER_URL,
): AutomatonGrabberParsedApi {
    return testApiFromServers(listOf(testServer(*requests, name = serverName, url = serverUrl)))
}

/**
 * Creates a desired API from independent server trees.
 *
 * @param servers desired server trees.
 * @return desired API tree.
 */
internal fun testApiFromServers(servers: List<AutomatonGrabberParsedApi.Server>): AutomatonGrabberParsedApi {
    return AutomatonGrabberParsedApi(
        info = AutomatonGrabberParsedApi.Info(name = "Grabber test", description = null),
        servers = servers,
    )
}

/**
 * Creates a server tree.
 *
 * @param requests requests included in the server.
 * @param name server display name.
 * @param url server business key.
 * @return server test fixture.
 */
internal fun testServer(
    vararg requests: ParsedApiRequest,
    name: String = "Test server",
    url: String = TEST_SERVER_URL,
): AutomatonGrabberParsedApi.Server {
    return AutomatonGrabberParsedApi.Server(name = name, url = url, requests = requests.toList())
}

/**
 * Creates an HTTP request with configurable schemas and responses.
 *
 * @param path request path.
 * @param type HTTP method.
 * @param description request description.
 * @param pathParameters path parameter schema.
 * @param requestData request schema.
 * @param responses responses grouped by HTTP status code.
 * @param status status supplied to synchronization.
 * @return HTTP request test fixture.
 */
internal fun testRequest(
    path: String,
    type: HttpRequestType = HttpRequestType.GET,
    description: String = "Test request",
    pathParameters: PathSchema = PathSchema(),
    requestData: RequestData = RequestData(),
    responses: Map<Int, ResponseData> = mapOf(200 to testResponse()),
    status: HttpRequestLifecycleStatus = HttpRequestLifecycleStatus.ACTIVE,
): ParsedApiRequest.Http {
    return ParsedApiRequest.Http(
        path = path,
        pathParameters = pathParameters,
        type = type,
        description = description,
        requestData = requestData,
        responseData = responses,
        status = status,
    )
}

/**
 * Creates a response schema.
 *
 * @param description response description.
 * @param headers response headers.
 * @param body response body schema.
 * @return response test fixture.
 */
internal fun testResponse(
    description: String = "Successful response",
    headers: List<Header> = emptyList(),
    body: Body? = Body.Json(
        JsonSchema.ObjectValue(
            properties = mapOf("message" to SchemaValue.StringValue),
            required = setOf("message"),
        ),
    ),
): ResponseData {
    return ResponseData(description = description, headers = headers, body = body)
}

/**
 * Creates a concrete response matching the default response schema.
 *
 * @param message value of the required message property.
 * @return valid mock response data.
 */
internal fun testMockResponse(message: String = "ok"): MockResponseData {
    return MockResponseData(
        body = MockResponseBody.Json(
            MockJsonValue.ObjectValue(
                properties = mapOf("message" to MockJsonValue.StringValue(message)),
            ),
        ),
    )
}

/**
 * Finds an HTTP request in a stored API tree.
 *
 * @param path request path.
 * @param serverUrl parent server URL.
 * @param type HTTP method.
 * @return matching HTTP request.
 */
internal fun AutomatonGrabberParsedApi.storedRequest(
    path: String,
    serverUrl: String = TEST_SERVER_URL,
    type: HttpRequestType = HttpRequestType.GET,
): ParsedApiRequest.Http {
    return servers.single { it.url == serverUrl }.requests.filterIsInstance<ParsedApiRequest.Http>()
        .single { it.path == path && it.type == type }
}
