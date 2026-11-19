package com.digitalsamurai.automaton.test

import com.digitalsamurai.automaton.api.Automaton
import com.digitalsamurai.automaton.backend.android.kaspresso.AndroidAppActivity
import com.digitalsamurai.automaton.backend.android.kaspresso.AndroidKaspressoGenerator
import com.digitalsamurai.automaton.backend.api.AutomatonBackendBase
import com.digitalsamurai.automaton.com.digitalsamurai.automaton.backend.manual.ManualTestCaseGenerator
import com.digitalsamurai.automaton.com.digitalsamurai.automaton.backend.manual.language.Language
import com.digitalsamurai.automaton.creator.creator
import com.digitalsamurai.automaton.frontend.api.AutomatonResult
import com.digitalsamurai.automaton.frontend.yaml.YamlFrontend
import com.digitalsamurai.automaton.frontend.yaml.YamlInput
import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileFrontend
import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileInput
import com.digitalsamurai.automaton.grabber.grabber
import com.digitalsamurai.automaton.grabber.representation.getOrThrow
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMockValidationStatus
import com.digitalsamurai.automaton.grabber.representation.mocks.MockJsonValue
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseBody
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.Body
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestLifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.JsonSchema
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.RequestData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.SchemaValue
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSActorMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.mongo
import com.digitalsamurai.automaton.integrator.files.FileIntegrator
import com.digitalsamurai.automaton.logger.api.AutomatonLogger
import com.digitalsamurai.automaton.logger.terminal.TerminalLogger
import com.mongodb.kotlin.client.coroutine.MongoClient
import io.swagger.v3.core.util.Json
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Runs the selected manual check.
 *
 * @return Unit after the selected check finishes.
 */
fun main(): Unit = runBlocking {
//    checkCreator()
    checkHttpRequestPolicies()
}

/**
 * Runs the existing creator checks.
 *
 * @return Unit after all configured creator results are received.
 */
private suspend fun checkCreator() {
    val yamlFrontend = YamlFrontend()
    val resultFlow = MutableSharedFlow<AutomatonResult>(extraBufferCapacity = 10, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val creator = Automaton.creator.factory(
        frontend = yamlFrontend,
    ) {
        // TODO если взять за факт то, что
        backends(
            AutomatonBackendBase(
                generator = ManualTestCaseGenerator(Language.RU),
                integrator = FileIntegrator(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/creator/outputs")),
            ),
            AutomatonBackendBase(
                generator = AndroidKaspressoGenerator(
                    appPackage = "com.digitalsamurai.automaton.sample",
                    activity = AndroidAppActivity(
                        activityPackage = "com.digitalsamurai.automaton.sample.presentation.main",
                        name = "MainActivity",
                    ),
                    composeApp = true,
                    mockWebserverHost = "127.0.0.1",
                    mockWebServerPort = 8080,
                ),
                integrator = FileIntegrator(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/android/app/src/androidTest/java/com/digitalsamurai/automaton/sample"))
            )
        )
        logger(TerminalLogger(enabledLevels = AutomatonLogger.LogLevel.entries.toSet()))
        resultFlow(resultFlow)
    }
    val start = System.currentTimeMillis()
//    yamlFrontend.compile(YamlInput(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/creator/test_anonymous_auth.yaml")))
    yamlFrontend.compile(YamlInput(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/creator/test_success_auth.yaml")))
    yamlFrontend.compile(YamlInput(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/creator/test_linear_image_generation.yaml")))
    yamlFrontend.compile(YamlInput(File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/creator/test_neighbor_image_generation.yaml")))

    resultFlow.take(3).collect { result ->
        println(result)
    }
    println("FINISHED: ${System.currentTimeMillis() - start}")
}

/**
 * Builds the grabber, maps the frontback specification and saves it as a MongoDB document tree.
 *
 * @return Unit after the specification is parsed, synchronized and printed.
 */
private suspend fun checkGrabber() {
    val storageFactory = Automaton.grabber.storages.mongo {
        connectionString = "mongodb://localhost:27017"
        databaseName = "automaton"
        collectionName = "grabber_sync_stubs"
    }
    val grabberFactory = Automaton.grabber.factory(storageFactory)
    val grabber = grabberFactory.build()
    val frontend = OpenApiFileFrontend(grabber)
    val syncResult = frontend.grab(
        input = OpenApiFileInput(
            File("/Users/nugaev.andrey/Desktop/Projects/Automaton/samples/tests/grabber/frontback-openapi.yaml")
        ),
        meta = SaaSMongoStorageMeta(
            teamId = "frontback-team",
            actor = SaaSActorMeta.Integration(id = "frontback-openapi"),
            sourceRevision = "frontback-openapi-1",
        ),
    )
    println(syncResult)
}

/**
 * Runs end-to-end checks for HTTP request status policies against an isolated MongoDB collection.
 *
 * @return Unit after every check succeeds and the test collection is removed.
 */
private suspend fun checkHttpRequestPolicies() {
    val connectionString = "mongodb://localhost:27017"
    val databaseName = "automaton"
    val collectionName = "grabber_http_request_policy_test"
    val teamId = "http-request-policy-test-team"
    MongoClient.create(connectionString).use { client ->
        val testCollection = client.getDatabase(databaseName).getCollection<org.bson.Document>(collectionName)
        testCollection.drop()
        try {
            val storageFactory = Automaton.grabber.storages.mongo {
                this.connectionString = connectionString
                this.databaseName = databaseName
                this.collectionName = collectionName
            }
            val grabber = Automaton.grabber.factory(storageFactory).build()
            val integrationMeta = SaaSMongoStorageMeta(
                teamId = teamId,
                actor = SaaSActorMeta.Integration(id = "http-request-policy-test"),
                sourceRevision = "revision-1",
            )
            val userMeta = SaaSMongoStorageMeta(
                teamId = teamId,
                actor = SaaSActorMeta.User(id = "http-request-policy-test-user"),
            )

            suspend fun requestDocument(path: String): org.bson.Document {
                return testCollection.find(
                    com.mongodb.client.model.Filters.and(
                        com.mongodb.client.model.Filters.eq("metadata.teamId", teamId),
                        com.mongodb.client.model.Filters.eq("nodeType", "http_request"),
                        com.mongodb.client.model.Filters.eq("path", path),
                    ),
                ).toList().single()
            }

            suspend fun mockDocument(): org.bson.Document {
                return testCollection.find(
                    com.mongodb.client.model.Filters.and(
                        com.mongodb.client.model.Filters.eq("metadata.teamId", teamId),
                        com.mongodb.client.model.Filters.eq("nodeType", "mock"),
                        com.mongodb.client.model.Filters.eq("mockId", "dependent200"),
                    ),
                ).toList().single()
            }

            suspend fun documentVersions(): Map<String, Long> {
                return testCollection.find(com.mongodb.client.model.Filters.eq("metadata.teamId", teamId))
                    .toList()
                    .associate { document ->
                        document.getObjectId("_id").toHexString() to
                            document.get("metadata", org.bson.Document::class.java)
                                .get("version", Number::class.java).toLong()
                    }
            }

            fun storedRequest(api: AutomatonGrabberParsedApi, path: String): ParsedApiRequest.Http {
                return api.servers.single().requests.filterIsInstance<ParsedApiRequest.Http>()
                    .single { it.path == path }
            }

            val dependentRequest = policyRequest(
                path = "/dependent",
                description = "Initial dependent request",
                status = HttpRequestLifecycleStatus.INACTIVE,
            )
            val independentRequest = policyRequest(
                path = "/independent",
                description = "Independent request",
            )
            grabber.sync(
                request = SyncApi(policyApi(dependentRequest, independentRequest)),
                meta = integrationMeta,
            ).getOrThrow()
            var storedApi = grabber.getApi(integrationMeta).getOrThrow()
            check(storedRequest(storedApi, "/dependent").status == HttpRequestLifecycleStatus.ACTIVE)
            check(storedRequest(storedApi, "/independent").status == HttpRequestLifecycleStatus.ACTIVE)
            println("PASS: new requests are ACTIVE")

            val responseId = checkNotNull(storedRequest(storedApi, "/dependent").responseData.getValue(200).id)
            val mockResponse = MockResponseData(
                body = MockResponseBody.Json(
                    MockJsonValue.ObjectValue(
                        properties = mapOf("message" to MockJsonValue.StringValue("ok")),
                    ),
                ),
            )
            val addedMock = grabber.mockInteractor.addMock(
                request = AddMock(
                    id = "dependent200",
                    name = "Dependent response",
                    description = "HTTP request policy test mock",
                    responseData = mockResponse,
                    responseId = responseId,
                ),
                meta = userMeta,
            ).getOrThrow()
            check(addedMock.status.validation == AutomatonGrabberMockValidationStatus.VALID)
            println("PASS: mock is added as VALID")

            val updatedDependentRequest = dependentRequest.copy(description = "Changed dependent request")
            grabber.sync(
                request = SyncApi(policyApi(updatedDependentRequest, independentRequest)),
                meta = integrationMeta,
            ).getOrThrow()
            check(mockDocument().get("status", org.bson.Document::class.java).getString("validation") ==
                "REQUIRES_VALIDATION")
            check(mockDocument().get("status", org.bson.Document::class.java).getString("lifecycle") == "ACTIVE")
            println("PASS: request update marks mocks as REQUIRES_VALIDATION")

            grabber.sync(
                request = SyncApi(policyApi(independentRequest)),
                meta = integrationMeta,
            ).getOrThrow()
            storedApi = grabber.getApi(integrationMeta).getOrThrow()
            check(storedRequest(storedApi, "/dependent").status == HttpRequestLifecycleStatus.INACTIVE)
            check(storedRequest(storedApi, "/dependent").responseData.getValue(200).id == responseId)
            check(requestDocument("/dependent").getString("status") == "INACTIVE")
            check(mockDocument().get("status", org.bson.Document::class.java).getString("validation") ==
                "REQUIRES_VALIDATION")
            println("PASS: dependent request is deactivated and its response is preserved")

            val versionsBeforeRepeatedSync = documentVersions()
            grabber.sync(
                request = SyncApi(policyApi(independentRequest)),
                meta = integrationMeta,
            ).getOrThrow()
            check(documentVersions() == versionsBeforeRepeatedSync)
            println("PASS: repeated deactivation performs no writes")

            grabber.sync(
                request = SyncApi(policyApi()),
                meta = integrationMeta,
            ).getOrThrow()
            storedApi = grabber.getApi(integrationMeta).getOrThrow()
            check(storedApi.servers.single().requests.single() == storedRequest(storedApi, "/dependent"))
            check(
                testCollection.find(
                    com.mongodb.client.model.Filters.and(
                        com.mongodb.client.model.Filters.eq("metadata.teamId", teamId),
                        com.mongodb.client.model.Filters.eq("path", "/independent"),
                    ),
                ).toList().isEmpty(),
            )
            check(storedRequest(storedApi, "/dependent").status == HttpRequestLifecycleStatus.INACTIVE)
            println("PASS: independent request is deleted and dependent subtree is retained")
        } finally {
            testCollection.drop()
        }
    }
    println("HTTP request policy checks finished successfully")
}

/**
 * Creates an HTTP request with a simple required JSON response for policy checks.
 *
 * @param path request path.
 * @param description request description.
 * @param status status supplied to the synchronization input.
 * @return HTTP request test fixture.
 */
private fun policyRequest(
    path: String,
    description: String,
    status: HttpRequestLifecycleStatus = HttpRequestLifecycleStatus.ACTIVE,
): ParsedApiRequest.Http {
    return ParsedApiRequest.Http(
        path = path,
        type = HttpRequestType.GET,
        description = description,
        requestData = RequestData(),
        responseData = mapOf(
            200 to ResponseData(
                description = "Successful response",
                body = Body.Json(
                    JsonSchema.ObjectValue(
                        properties = mapOf("message" to SchemaValue.StringValue),
                        required = setOf("message"),
                    ),
                ),
            ),
        ),
        status = status,
    )
}

/**
 * Creates a single-server API tree for policy checks.
 *
 * @param requests HTTP requests included in the desired state.
 * @return API test fixture.
 */
private fun policyApi(vararg requests: ParsedApiRequest): AutomatonGrabberParsedApi {
    return AutomatonGrabberParsedApi(
        info = AutomatonGrabberParsedApi.Info(name = "Policy test", description = null),
        servers = listOf(
            AutomatonGrabberParsedApi.Server(
                name = "Policy test server",
                url = "http://policy.test",
                requests = requests.toList(),
            ),
        ),
    )
}