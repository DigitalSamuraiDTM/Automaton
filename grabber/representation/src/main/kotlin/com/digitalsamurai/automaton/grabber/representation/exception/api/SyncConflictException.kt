package com.digitalsamurai.automaton.grabber.representation.exception.api

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey

/** Синхронизация узла API конфликтует с его актуальным состоянием или бизнес-ключом. */
public data class SyncConflictException(
    val node: AutomatonGrabberNodeKey,
    val expectedVersion: Long?,
    val reason: String?,
) : SyncException(message = reason)
