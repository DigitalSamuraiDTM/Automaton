package com.digitalsamurai.automaton.grabber.frontend.saas.support

import com.digitalsamurai.automaton.api.Automaton
import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.grabber
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.mongo
import com.digitalsamurai.automaton.grabber.frontend.saas.GrabberRestMetadata
import com.digitalsamurai.automaton.grabber.frontend.saas.automatonGrabberRest
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import io.ktor.server.application.Application
import kotlinx.coroutines.runBlocking
import org.bson.Document
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInfo

private const val MONGODB_URI_PROPERTY = "automaton.test.mongodb.uri"
private const val MONGODB_URI_ENVIRONMENT = "AUTOMATON_TEST_MONGODB_URI"
private const val MONGODB_DATABASE_PROPERTY = "automaton.test.mongodb.database"
private const val MONGODB_DATABASE_ENVIRONMENT = "AUTOMATON_TEST_MONGODB_DATABASE"
private const val DEFAULT_MONGODB_URI = "mongodb://localhost:27017/?directConnection=true"
private const val DEFAULT_MONGODB_DATABASE = "automaton_test"

internal abstract class RestMongoTestFixture {

    private lateinit var client: MongoClient
    private lateinit var collection: MongoCollection<Document>
    private lateinit var grabber: AutomatonGrabber<SaaSMongoStorageMeta>
    private lateinit var metadata: GrabberRestMetadata

    /**
     * Creates an isolated MongoDB collection, team metadata and Grabber for the current test.
     *
     * @param testInfo JUnit test identity used in collection and team names.
     * @return Unit after the collection is cleaned and the REST dependencies are built.
     */
    @BeforeEach
    fun setUpRest(testInfo: TestInfo) {
        val connectionString = setting(MONGODB_URI_PROPERTY, MONGODB_URI_ENVIRONMENT, DEFAULT_MONGODB_URI)
        val databaseName = setting(
            MONGODB_DATABASE_PROPERTY,
            MONGODB_DATABASE_ENVIRONMENT,
            DEFAULT_MONGODB_DATABASE,
        )
        val className = testInfo.testClass.orElseThrow().simpleName
        val methodName = testInfo.testMethod.orElseThrow().name
        val collectionName = "automaton_grabber_test_${className}_$methodName"
        val teamId = "${collectionName}_team"
        client = MongoClient.create(connectionString)
        collection = client.getDatabase(databaseName).getCollection(collectionName)
        runBlocking { collection.drop() }
        val storageFactory = Automaton.grabber.storages.mongo {
            this.connectionString = connectionString
            this.databaseName = databaseName
            this.collectionName = collectionName
        }
        grabber = Automaton.grabber.factory(storageFactory).build()
        metadata = GrabberRestMetadata(
            user = SaaSMongoStorageMeta(
                teamId = teamId,
                actor = SaaSActorMeta.User("rest-test-user"),
            ),
            openApiSync = SaaSMongoStorageMeta(
                teamId = teamId,
                actor = SaaSActorMeta.Integration("rest-openapi-test"),
                sourceRevision = "rest-test-revision",
            ),
        )
    }

    /**
     * Installs the production REST configuration with test-specific server-side metadata.
     *
     * @return Unit after the application module is configured.
     */
    internal fun Application.configureRest() {
        automatonGrabberRest(grabber, metadata)
    }

    /**
     * Drops only the current test collection and closes all allocated resources.
     *
     * @return Unit after cleanup finishes, including failed tests.
     */
    @AfterEach
    fun cleanUpRest() {
        try {
            if (::collection.isInitialized) runBlocking { collection.drop() }
        } finally {
            if (::grabber.isInitialized) grabber.close()
            if (::client.isInitialized) client.close()
        }
    }

    /**
     * Resolves shared MongoDB test configuration by its precedence order.
     *
     * @param property JVM system property name.
     * @param environment environment variable name.
     * @param defaultValue safe local development default.
     * @return configured setting value.
     */
    private fun setting(property: String, environment: String, defaultValue: String): String {
        return System.getProperty(property) ?: System.getenv(environment) ?: defaultValue
    }
}
