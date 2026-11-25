package com.digitalsamurai.automaton.grabber.frontend.saas.routes

import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import io.ktor.server.routing.RoutingContext

/**
 * Reads a required query parameter.
 *
 * @param name query parameter name.
 * @return non-blank query parameter value.
 */
internal fun RoutingContext.requiredQuery(name: String): String {
    return call.request.queryParameters[name]?.takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException("Missing required query parameter '$name'")
}

/**
 * Reads and converts the required HTTP method query parameter.
 *
 * @return transport HTTP method.
 */
internal fun RoutingContext.requiredHttpMethod(): HttpMethodDto {
    val value = requiredQuery("type").uppercase()
    return runCatching { HttpMethodDto.valueOf(value) }
        .getOrElse { throw IllegalArgumentException("Unsupported HTTP method '$value'") }
}
