package com.digitalsamurai.automaton.grabber.support

import com.digitalsamurai.automaton.api.Automaton
import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.grabber
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.mongo
import com.mongodb.client.model.Filters
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.bson.Document
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInfo

internal abstract class MongoTestFixture {

    private lateinit var client: MongoClient
    protected lateinit var collection: MongoCollection<Document>
    protected lateinit var grabber: AutomatonGrabber<SaaSMongoStorageMeta>
    protected lateinit var teamId: String

    protected val integrationMeta: SaaSMongoStorageMeta
        get() = SaaSMongoStorageMeta(
            teamId = teamId,
            actor = SaaSActorMeta.Integration(id = "test-integration"),
            sourceRevision = "test-revision",
        )

    protected val userMeta: SaaSMongoStorageMeta
        get() = SaaSMongoStorageMeta(
            teamId = teamId,
            actor = SaaSActorMeta.User(id = "test-user"),
        )

    /**
     * Creates an isolated collection and a Grabber for the current test.
     *
     * @param testInfo JUnit test identity used in the collection name.
     * @return Unit after the collection is cleaned and the Grabber is built.
     */
    @BeforeEach
    fun setUpMongo(testInfo: TestInfo) {
        val config = loadMongoTestConfig()
        val className = testInfo.testClass.orElseThrow().simpleName
        val methodName = testInfo.testMethod.orElseThrow().name
        val collectionName = "automaton_grabber_test_${className}_$methodName"
        teamId = "${collectionName}_team"
        client = MongoClient.create(config.connectionString)
        collection = client.getDatabase(config.databaseName).getCollection(collectionName)
        runBlocking { collection.drop() }
        val storageFactory = Automaton.grabber.storages.mongo {
            connectionString = config.connectionString
            databaseName = config.databaseName
            this.collectionName = collectionName
        }
        grabber = Automaton.grabber.factory(storageFactory).build()
    }

    /**
     * Removes the current test collection and closes allocated resources.
     *
     * @return Unit after cleanup finishes, including failed tests.
     */
    @AfterEach
    fun cleanUpMongo() {
        try {
            if (::collection.isInitialized) runBlocking { collection.drop() }
        } finally {
            if (::grabber.isInitialized) grabber.close()
            if (::client.isInitialized) client.close()
        }
    }

    /**
     * Synchronizes a desired API and expects success.
     *
     * @param api desired API tree.
     * @param meta operation metadata.
     * @return applied synchronization diff.
     */
    protected suspend fun sync(
        api: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta = integrationMeta,
    ): AutomatonGrabberParsedApiDiff {
        return grabber.sync(SyncApi(api), meta).getOrThrow()
    }

    /**
     * Reads the complete API tree and expects success.
     *
     * @return stored API tree.
     */
    protected suspend fun storedApi(): AutomatonGrabberParsedApi {
        return grabber.getApi(integrationMeta).getOrThrow()
    }

    /**
     * Finds one document in the current test scope.
     *
     * @param nodeType stored node type.
     * @param field document field name.
     * @param value expected field value.
     * @return matching BSON document.
     */
    protected suspend fun document(nodeType: String, field: String, value: String): Document {
        return collection.find(
            Filters.and(
                Filters.eq("metadata.teamId", teamId),
                Filters.eq("nodeType", nodeType),
                Filters.eq(field, value),
            ),
        ).toList().single()
    }

    /**
     * Reads all documents of a node type in the current test scope.
     *
     * @param nodeType stored node type.
     * @return matching BSON documents.
     */
    protected suspend fun documents(nodeType: String): List<Document> {
        return collection.find(
            Filters.and(
                Filters.eq("metadata.teamId", teamId),
                Filters.eq("nodeType", nodeType),
            ),
        ).toList()
    }

    /**
     * Captures persisted versions of every document in the current test scope.
     *
     * @return document identifiers mapped to their metadata versions.
     */
    protected suspend fun documentVersions(): Map<String, Long> {
        return collection.find(Filters.eq("metadata.teamId", teamId)).toList().associate { document ->
            document.getObjectId("_id").toHexString() to
                document.get("metadata", Document::class.java).get("version", Number::class.java).toLong()
        }
    }
}
