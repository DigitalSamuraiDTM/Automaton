package com.digitalsamurai.automaton.saas.server.grabber

import com.digitalsamurai.automaton.api.Automaton
import com.digitalsamurai.automaton.grabber.frontend.saas.saas
import com.digitalsamurai.automaton.grabber.grabber
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.mongo

private const val DEFAULT_PORT = "8080"
private const val DEFAULT_MONGODB_URI = "mongodb://localhost:27017/?directConnection=true"
private const val DEFAULT_MONGODB_DATABASE = "automaton"
private const val DEFAULT_MONGODB_COLLECTION = "grabber_nodes"

/**
 * Builds Grabber with MongoDB and starts its configured SaaS frontend.
 *
 * @return Unit after the frontend stops and Grabber resources are closed.
 */
public fun main() {

    val storageFactory = Automaton.grabber.storages.mongo {
        connectionString = environment("AUTOMATON_MONGODB_URI", DEFAULT_MONGODB_URI)
        databaseName = environment("AUTOMATON_MONGODB_DATABASE", DEFAULT_MONGODB_DATABASE)
        collectionName = environment("AUTOMATON_MONGODB_COLLECTION", DEFAULT_MONGODB_COLLECTION)
    }
    val grabber = Automaton.grabber.factory(storageFactory).build()
    val frontend = Automaton.grabber.frontends.saas(grabber) {
        this.port = environment("AUTOMATON_HTTP_PORT", DEFAULT_PORT).toInt()
    }
    try {
        frontend.start()
    } finally {
        grabber.close()
    }
}

/**
 * Reads an environment setting with a local development default.
 *
 * @param name environment variable name.
 * @param defaultValue value used when the variable is absent or blank.
 * @return resolved configuration value.
 */
private fun environment(name: String, defaultValue: String): String {
    return System.getenv(name)?.takeIf { it.isNotBlank() } ?: defaultValue
}
