package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.saas.contracts.ApiDiffDto
import com.digitalsamurai.automaton.saas.contracts.HttpMethodDto
import com.digitalsamurai.automaton.saas.contracts.NodeChangeDto
import com.digitalsamurai.automaton.saas.contracts.NodeChangeTypeDto
import com.digitalsamurai.automaton.saas.contracts.NodeKeyDto

/**
 * Converts a domain API diff to its transport representation.
 *
 * @return serializable API diff.
 */
internal fun AutomatonGrabberParsedApiDiff.toDto(): ApiDiffDto {
    return ApiDiffDto(changes = changes.map { it.toDto() })
}

/**
 * Converts one domain node change to its transport representation.
 *
 * @return serializable node change.
 */
private fun AutomatonGrabberNodeChange.toDto(): NodeChangeDto {
    return NodeChangeDto(
        node = node.toDto(),
        type = NodeChangeTypeDto.valueOf(type.name),
        changedFields = changedFields,
    )
}

/**
 * Converts a domain node business key to its transport representation.
 *
 * @return serializable server, request or response key.
 */
private fun AutomatonGrabberNodeKey.toDto(): NodeKeyDto {
    return when (this) {
        is AutomatonGrabberNodeKey.Server -> NodeKeyDto.Server(url)
        is AutomatonGrabberNodeKey.HttpRequest -> NodeKeyDto.HttpRequest(
            serverUrl = serverUrl,
            method = HttpMethodDto.valueOf(type.name),
            path = path,
        )
        is AutomatonGrabberNodeKey.Response -> NodeKeyDto.Response(
            serverUrl = serverUrl,
            requestType = HttpMethodDto.valueOf(requestType.name),
            path = path,
            statusCode = statusCode,
        )
    }
}
