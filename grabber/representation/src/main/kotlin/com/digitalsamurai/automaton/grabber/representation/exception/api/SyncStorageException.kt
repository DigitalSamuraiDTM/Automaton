package com.digitalsamurai.automaton.grabber.representation.exception.api

/** Хранилище не смогло выполнить синхронизацию дерева API. */
public class SyncStorageException(cause: Throwable) : SyncException(
    message = "Unable to synchronize the API in storage",
    cause = cause,
)
