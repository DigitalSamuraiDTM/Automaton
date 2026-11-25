package com.digitalsamurai.automaton.saas.contracts

import kotlinx.serialization.Serializable

@Serializable
public data class ErrorResponseDto(
    val code: String,
    val message: String,
    val details: List<String> = emptyList(),
)
