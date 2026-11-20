package com.digitalsamurai.automaton.grabber.support

private const val MONGODB_URI_PROPERTY = "automaton.test.mongodb.uri"
private const val MONGODB_URI_ENVIRONMENT = "AUTOMATON_TEST_MONGODB_URI"
private const val MONGODB_DATABASE_PROPERTY = "automaton.test.mongodb.database"
private const val MONGODB_DATABASE_ENVIRONMENT = "AUTOMATON_TEST_MONGODB_DATABASE"
private const val DEFAULT_MONGODB_URI = "mongodb://localhost:27017/?directConnection=true"
private const val DEFAULT_MONGODB_DATABASE = "automaton_test"

internal data class MongoTestConfig(
    val connectionString: String,
    val databaseName: String,
)

/**
 * Loads MongoDB test configuration from system properties, environment variables or safe defaults.
 *
 * @return resolved MongoDB test configuration.
 */
internal fun loadMongoTestConfig(): MongoTestConfig {
    return MongoTestConfig(
        connectionString = mongoSetting(
            property = MONGODB_URI_PROPERTY,
            environment = MONGODB_URI_ENVIRONMENT,
            defaultValue = DEFAULT_MONGODB_URI,
        ),
        databaseName = mongoSetting(
            property = MONGODB_DATABASE_PROPERTY,
            environment = MONGODB_DATABASE_ENVIRONMENT,
            defaultValue = DEFAULT_MONGODB_DATABASE,
        ),
    )
}

/**
 * Resolves one MongoDB setting by its precedence order.
 *
 * @param property JVM system property name.
 * @param environment environment variable name.
 * @param defaultValue local development default.
 * @return configured setting value.
 */
private fun mongoSetting(property: String, environment: String, defaultValue: String): String {
    return System.getProperty(property) ?: System.getenv(environment) ?: defaultValue
}
