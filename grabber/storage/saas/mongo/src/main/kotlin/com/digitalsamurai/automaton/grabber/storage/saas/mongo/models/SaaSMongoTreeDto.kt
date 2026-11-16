package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

internal data class SaaSMongoTreeDto(
    val url: String,
    val nodes: List<SaaSMongoNodeDto>,
)
