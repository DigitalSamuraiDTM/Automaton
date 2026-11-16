package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import kotlinx.serialization.Serializable

@Serializable
internal enum class SaaSMongoHttpRequestTypeDto {
    GET,
    POST,
    PUT,
    PATCH,
    DELETE,
    HEAD,
    OPTIONS,
    TRACE,
}

internal fun SaaSMongoHttpRequestTypeDto.toDomain(): HttpRequestType = when (this) {
    SaaSMongoHttpRequestTypeDto.GET -> HttpRequestType.GET
    SaaSMongoHttpRequestTypeDto.POST -> HttpRequestType.POST
    SaaSMongoHttpRequestTypeDto.PUT -> HttpRequestType.PUT
    SaaSMongoHttpRequestTypeDto.PATCH -> HttpRequestType.PATCH
    SaaSMongoHttpRequestTypeDto.DELETE -> HttpRequestType.DELETE
    SaaSMongoHttpRequestTypeDto.HEAD -> HttpRequestType.HEAD
    SaaSMongoHttpRequestTypeDto.OPTIONS -> HttpRequestType.OPTIONS
    SaaSMongoHttpRequestTypeDto.TRACE -> HttpRequestType.TRACE
}

internal fun HttpRequestType.toDto(): SaaSMongoHttpRequestTypeDto = when (this) {
    HttpRequestType.GET -> SaaSMongoHttpRequestTypeDto.GET
    HttpRequestType.POST -> SaaSMongoHttpRequestTypeDto.POST
    HttpRequestType.PUT -> SaaSMongoHttpRequestTypeDto.PUT
    HttpRequestType.PATCH -> SaaSMongoHttpRequestTypeDto.PATCH
    HttpRequestType.DELETE -> SaaSMongoHttpRequestTypeDto.DELETE
    HttpRequestType.HEAD -> SaaSMongoHttpRequestTypeDto.HEAD
    HttpRequestType.OPTIONS -> SaaSMongoHttpRequestTypeDto.OPTIONS
    HttpRequestType.TRACE -> SaaSMongoHttpRequestTypeDto.TRACE
}