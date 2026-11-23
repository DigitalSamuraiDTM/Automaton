package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.api.GetApiException
import com.digitalsamurai.automaton.grabber.representation.exception.api.GetApiStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncConflictException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncException
import com.digitalsamurai.automaton.grabber.representation.exception.api.SyncStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.HttpRequestNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.InvalidResponse
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerConcurrentModification
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerManagedByIntegration
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.TeamAccessDenied
import com.digitalsamurai.automaton.grabber.representation.exception.common.UserActorRequired
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.AddMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DeactivateMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DeleteMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.DuplicateMockIdException
import com.digitalsamurai.automaton.grabber.representation.exception.mocks.UpdateMockStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.AddHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeactivateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DeleteHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.DuplicateHttpRequestException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.HttpRequestHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.ResponseHasMocksException
import com.digitalsamurai.automaton.grabber.representation.exception.requests.UpdateHttpRequestStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.AddServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeactivateServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DeleteServerStorageException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.DuplicateServerException
import com.digitalsamurai.automaton.grabber.representation.exception.servers.ServerHasRequestsException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.policies.mocks.applyAddStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.mocks.applyDeactivateStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.mocks.applyRequestChangeStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.mocks.applyUpdateStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.parsedapi.LifecycleStatus
import com.digitalsamurai.automaton.grabber.representation.parsedapi.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.compare
import com.digitalsamurai.automaton.grabber.representation.request.AddHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.AddMock
import com.digitalsamurai.automaton.grabber.representation.request.AddServer
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateMock
import com.digitalsamurai.automaton.grabber.representation.request.DeactivateServer
import com.digitalsamurai.automaton.grabber.representation.request.DeleteHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.DeleteMock
import com.digitalsamurai.automaton.grabber.representation.request.DeleteServer
import com.digitalsamurai.automaton.grabber.representation.request.SyncApi
import com.digitalsamurai.automaton.grabber.representation.request.UpdateHttpRequest
import com.digitalsamurai.automaton.grabber.representation.request.UpdateMock
import com.digitalsamurai.automaton.grabber.representation.policies.requests.HttpRequestRemovalAction
import com.digitalsamurai.automaton.grabber.representation.policies.requests.applyAddStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.requests.applyDeactivateStatusPolicy as applyHttpRequestDeactivateStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.requests.resolveRemovalStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.runCatching
import com.digitalsamurai.automaton.grabber.representation.policies.servers.applyAddStatusPolicy as applyServerAddStatusPolicy
import com.digitalsamurai.automaton.grabber.representation.policies.servers.applyDeactivateStatusPolicy as applyServerDeactivateStatusPolicy
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.ext.SaaSMongoStorageExt
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSActorDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSManagementMetaDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoHttpRequestDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoHttpResponseDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoMockDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeMetadataDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoServerDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoTreeDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDomain
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDto
import com.mongodb.MongoWriteException
import com.mongodb.client.model.FindOneAndUpdateOptions
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.ReturnDocument
import com.mongodb.client.model.Updates
import com.mongodb.kotlin.client.coroutine.ClientSession
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.runBlocking
import org.bson.BsonDocument
import org.bson.BsonString
import org.bson.types.ObjectId
import java.time.Instant

internal class SaaSMongoStorage(
    private val client: MongoClient,
    private val collection: MongoCollection<SaaSMongoNodeDto>,
) : AutomatonGrabberStorage<SaaSMongoStorageMeta>, SaaSMongoStorageExt, AutoCloseable {

    init {
        runBlocking {
            createBusinessKeyIndexes()
        }
    }

    /**
     * Creates unique indexes for the business keys of all node types.
     *
     * @return Unit after MongoDB creates or confirms the indexes.
     */
    private suspend fun createBusinessKeyIndexes() {
        // TODO Изменение URL будет означать удаление старого сервера и создание нового дерева запросов.
        // TODO Для переезда существующего сервера на другой домен потребуется отдельный процесс миграции дерева и связей.
        createUniqueBusinessKeyIndex(
            nodeType = SERVER_NODE,
            fields = listOf("metadata.teamId", "url"),
            indexName = "unique_server_business_key",
        )
        createUniqueBusinessKeyIndex(
            nodeType = HTTP_REQUEST_NODE,
            fields = listOf("serverId", "type", "path"),
            indexName = "unique_http_request_business_key",
        )
        createUniqueBusinessKeyIndex(
            nodeType = RESPONSE_NODE,
            fields = listOf("requestId", "statusCode"),
            indexName = "unique_http_response_business_key",
        )
        createUniqueBusinessKeyIndex(
            nodeType = MOCK_NODE,
            fields = listOf("metadata.teamId", "mockId"),
            indexName = "unique_mock_id",
        )
    }

    /**
     * Creates a unique index only for documents of the specified node type.
     *
     * @param nodeType node type covered by the partial index.
     * @param fields ordered business-key fields.
     * @param indexName MongoDB index name.
     * @return Unit after MongoDB creates or confirms the index.
     */
    private suspend fun createUniqueBusinessKeyIndex(
        nodeType: String,
        fields: List<String>,
        indexName: String,
    ) {
        collection.createIndex(
            Indexes.ascending(fields),
            IndexOptions()
                .name(indexName)
                .unique(true)
                .partialFilterExpression(Filters.eq("nodeType", nodeType)),
        )
    }

    /**
     * Reads and reconstructs all server trees owned by the team.
     * The API info is empty because MongoDB has no API root document.
     *
     * @param meta MongoDB storage metadata containing the team identifier.
     * @return stored server trees or a typed read error.
     */
    override suspend fun getApi(
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi, GetApiException> {
        return runCatching(errorMapper = { GetApiStorageException(it) }) {
            val documents = collection.documents(meta.teamId)
            toParsedApi(documents)
        }
    }

    /**
     * Reconstructs domain trees from a consistent storage snapshot.
     *
     * @param documents server, request and response DTOs to reconstruct.
     * @return API representation with public response identifiers and without persistence metadata.
     */
    private fun toParsedApi(documents: List<SaaSMongoNodeDto>): AutomatonGrabberParsedApi {
        val servers = documents
            .filterIsInstance<SaaSMongoServerDto>()
            .sortedBy { it.url }
            .map { serverDocument ->
                val requests = documents
                    .filterIsInstance<SaaSMongoHttpRequestDto>()
                    .filter { it.serverId == serverDocument.id }
                    .sortedBy { it.path }
                    .map { requestDocument ->
                        val responses = documents
                            .filterIsInstance<SaaSMongoHttpResponseDto>()
                            .filter { it.requestId == requestDocument.id }
                        requestDocument.toDomain(responses)
                    }
                AutomatonGrabberParsedApi.Server(
                    name = serverDocument.name,
                    url = serverDocument.url,
                    requests = requests,
                    status = serverDocument.status.toDomain(),
                )
            }
        return AutomatonGrabberParsedApi(
            info = AutomatonGrabberParsedApi.Info(name = "", description = null),
            servers = servers,
        )
    }

    /**
     * Synchronizes the desired API using domain comparison, CAS updates and one atomic transaction.
     *
     * @param request command containing the desired API specification.
     * @param meta MongoDB storage metadata.
     * @return applied domain diff or a typed synchronization error.
     */
    override suspend fun syncApi(
        request: SyncApi,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, SyncException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? SyncException
                    ?: SyncStorageException(exception)
            },
        ) {
            val currentDocuments = collection.documents(meta.teamId)
            val managedDocuments = currentDocuments.filter { it !is SaaSMongoMockDto && isManaged(it, meta) }
            val diff = toParsedApi(managedDocuments).compare(request.parsedApi)
            val operations = createWriteOperations(
                diff = diff,
                desiredApi = request.parsedApi,
                currentDocuments = managedDocuments,
                allDocuments = currentDocuments,
                meta = meta,
            )
            if (operations.isNotEmpty()) {
                client.withTransaction { session ->
                    applySyncOperations(session, operations, meta)
                }
            }
            diff
        }
    }

    /**
     * Adds an active manually managed server for the current user's team.
     *
     * @param request URL of the server to add.
     * @param meta MongoDB storage metadata.
     * @return added server or a typed uniqueness, actor or storage error.
     */
    override suspend fun addServer(
        request: AddServer,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: AddServerStorageException(exception)
            },
        ) {
            if (meta.actor !is SaaSActorMeta.User) {
                throw UserActorRequired(request.url)
            }
            val addedServer = AutomatonGrabberParsedApi.Server(
                name = request.url,
                url = request.url,
                requests = emptyList(),
            ).applyServerAddStatusPolicy()
            val document = SaaSMongoServerDto(
                id = ObjectId(),
                metadata = createNodeMetadata(meta),
                name = addedServer.name,
                url = addedServer.url,
                status = addedServer.status.toDto(),
            )
            try {
                collection.insertOne(document)
            } catch (exception: MongoWriteException) {
                throw DuplicateServerException(request.url, exception)
            }
            addedServer
        }
    }

    /**
     * Deletes a manually managed server only when it has no HTTP requests.
     *
     * @param request server URL business key.
     * @param meta MongoDB storage metadata.
     * @return deleted server or a typed dependency, access, concurrency or storage error.
     */
    override suspend fun deleteServer(
        request: DeleteServer,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeleteServerStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.url, meta)
            val documents = collection.documents(meta.teamId)
            val hasRequests = documents.filterIsInstance<SaaSMongoHttpRequestDto>()
                .any { it.serverId == serverDocument.id }
            if (hasRequests) {
                throw ServerHasRequestsException(request.url)
            }
            client.withTransaction { session ->
                collection.deleteByVersion(
                    session = session,
                    id = serverDocument.id,
                    expectedVersion = serverDocument.metadata.version,
                ) {
                    throw ServerConcurrentModification(request.url)
                }
            }
            AutomatonGrabberParsedApi.Server(
                name = serverDocument.name,
                url = serverDocument.url,
                requests = emptyList(),
                status = serverDocument.status.toDomain(),
            )
        }
    }

    /**
     * Deactivates a server, its requests and all dependent mocks in one transaction.
     * Responses retain their data and act as CAS guards against concurrent mock changes.
     *
     * @param request server URL business key.
     * @param meta MongoDB storage metadata.
     * @return inactive server tree or a typed access, concurrency or storage error.
     */
    override suspend fun deactivateServer(
        request: DeactivateServer,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi.Server, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeactivateServerStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.url, meta)
            val documents = collection.documents(meta.teamId)
            val requests = documents.filterIsInstance<SaaSMongoHttpRequestDto>()
                .filter { it.serverId == serverDocument.id }
            val requestIds = requests.map { it.id }.toSet()
            val responses = documents.filterIsInstance<SaaSMongoHttpResponseDto>()
                .filter { it.requestId in requestIds }
            val responseIds = responses.map { it.id }.toSet()
            val mocks = documents.filterIsInstance<SaaSMongoMockDto>()
                .filter { it.responseId in responseIds }
            val currentDomainRequests = requests.map { requestDocument ->
                requestDocument.toDomain(responses.filter { it.requestId == requestDocument.id })
            }
            val deactivatedServer = AutomatonGrabberParsedApi.Server(
                name = serverDocument.name,
                url = serverDocument.url,
                requests = currentDomainRequests,
            ).applyServerDeactivateStatusPolicy()
            val updatedServerDocument = serverDocument.copy(status = deactivatedServer.status.toDto())
            val updatedRequests = requests.mapNotNull { requestDocument ->
                if (requestDocument.status.toDomain() == LifecycleStatus.INACTIVE) {
                    null
                } else {
                    requestDocument.copy(status = LifecycleStatus.INACTIVE.toDto())
                }
            }
            val updatedMocks = mocks.mapNotNull { mock ->
                val deactivation = DeactivateMock(
                    mockId = mock.mockId,
                    responseId = mock.responseId.toHexString(),
                    version = mock.metadata.version,
                ).applyDeactivateStatusPolicy()
                val lifecycle = deactivation.lifecycle.toDto()
                if (mock.status.lifecycle == lifecycle) {
                    null
                } else {
                    mock.copy(status = mock.status.copy(lifecycle = lifecycle))
                }
            }
            val updatedRequestsById = updatedRequests.associateBy { it.id }

            if (updatedServerDocument != serverDocument || updatedRequests.isNotEmpty() || updatedMocks.isNotEmpty()) {
                val timestamp = Instant.now()
                client.withTransaction { session ->
                    if (updatedServerDocument != serverDocument) {
                        collection.replaceByVersion(
                            session = session,
                            id = serverDocument.id,
                            expectedVersion = serverDocument.metadata.version,
                            document = updatedServerDocument.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw ServerConcurrentModification(request.url)
                        }
                    }
                    updatedRequests.forEach { requestDocument ->
                        collection.replaceByVersion(
                            session = session,
                            id = requestDocument.id,
                            expectedVersion = requestDocument.metadata.version,
                            document = requestDocument.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw ServerConcurrentModification(request.url)
                        }
                    }
                    responses.forEach { response ->
                        collection.replaceByVersion(
                            session = session,
                            id = response.id,
                            expectedVersion = response.metadata.version,
                            document = response.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw ServerConcurrentModification(request.url)
                        }
                    }
                    updatedMocks.forEach { mock ->
                        collection.replaceByVersion(
                            session = session,
                            id = mock.id,
                            expectedVersion = mock.metadata.version,
                            document = mock.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw ServerConcurrentModification(request.url)
                        }
                    }
                }
            }
            deactivatedServer.copy(
                requests = requests.map { requestDocument ->
                    val updatedRequest = updatedRequestsById[requestDocument.id] ?: requestDocument
                    updatedRequest.toDomain(responses.filter { it.requestId == requestDocument.id })
                },
            )
        }
    }

    /**
     * Adds an active HTTP request and its responses to a manually managed team server.
     *
     * @param request parent server business key and HTTP request to add.
     * @param meta MongoDB storage metadata.
     * @return active HTTP request with persisted response identifiers or a typed error.
     */
    override suspend fun addHttpRequest(
        request: AddHttpRequest,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: AddHttpRequestStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.serverUrl, meta)
            val addedRequest = request.request.applyAddStatusPolicy()
            val documents = createHttpRequestDtos(
                request = addedRequest,
                serverId = serverDocument.id,
                metadata = createNodeMetadata(meta),
            )
            client.withTransaction { session ->
                collection.replaceByVersion(
                    session = session,
                    id = serverDocument.id,
                    expectedVersion = serverDocument.metadata.version,
                    document = serverDocument.withUpdatedMetadata(meta, Instant.now()),
                ) {
                    throw ServerConcurrentModification(request.serverUrl)
                }
                documents.forEach { document ->
                    collection.insertOneOr(session, document) { exception ->
                        throw DuplicateHttpRequestException(
                            serverUrl = request.serverUrl,
                            path = addedRequest.path,
                            type = addedRequest.type,
                            cause = exception,
                        )
                    }
                }
            }
            val requestDocument = documents.filterIsInstance<SaaSMongoHttpRequestDto>().single()
            val responses = documents.filterIsInstance<SaaSMongoHttpResponseDto>()
            requestDocument.toDomain(responses)
        }
    }

    /**
     * Updates an HTTP request and its responses and cascades mock validation in one transaction.
     *
     * @param request current HTTP request business key and new mutable request data.
     * @param meta MongoDB storage metadata.
     * @return updated HTTP request with persisted response identifiers or a typed error.
     */
    override suspend fun updateHttpRequest(
        request: UpdateHttpRequest,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: UpdateHttpRequestStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.serverUrl, meta)
            val documents = collection.documents(meta.teamId)
            val requestDocument = findHttpRequestDocument(
                documents = documents,
                serverId = serverDocument.id,
                serverUrl = request.serverUrl,
                path = request.path,
                type = request.type,
            )
            val currentResponses = documents.filterIsInstance<SaaSMongoHttpResponseDto>()
                .filter { it.requestId == requestDocument.id }
            val currentResponsesByStatus = currentResponses.associateBy { it.statusCode }
            val responseIds = currentResponses.map { it.id }.toSet()
            val mocks = documents.filterIsInstance<SaaSMongoMockDto>()
                .filter { it.responseId in responseIds }
            val updatedRequestDocument = requestDocument.copy(
                pathParameters = request.request.pathParameters.toDto(),
                description = request.request.description,
                requestData = request.request.requestData.toDto(),
            )
            val newResponseMetadata = createNodeMetadata(meta)
            val updatedResponses = request.request.responseData.map { (statusCode, response) ->
                val currentResponse = currentResponsesByStatus[statusCode]
                if (currentResponse == null) {
                    createResponseDto(
                        id = ObjectId(),
                        requestId = requestDocument.id,
                        metadata = newResponseMetadata,
                        statusCode = statusCode,
                        response = response,
                    )
                } else {
                    currentResponse.copy(
                        description = response.description,
                        headers = response.headers.map { it.toDto() },
                        body = response.body?.toDto(),
                    )
                }
            }
            val updatedResponsesById = updatedResponses.associateBy { it.id }
            val removedResponses = currentResponses.filterNot { it.id in updatedResponsesById }
            val removedResponseIds = removedResponses.map { it.id }.toSet()
            val dependentMock = mocks.firstOrNull { it.responseId in removedResponseIds }
            if (dependentMock != null) {
                val statusCode = removedResponses.first { it.id == dependentMock.responseId }.statusCode
                throw ResponseHasMocksException(
                    serverUrl = request.serverUrl,
                    path = request.path,
                    type = request.type,
                    statusCode = statusCode,
                )
            }
            val updatedMocks = mocks.mapNotNull { mock ->
                val updatedStatus = mock.toDomain().applyRequestChangeStatusPolicy().status.toDto()
                if (updatedStatus == mock.status) {
                    null
                } else {
                    mock.copy(status = updatedStatus)
                }
            }
            val currentResponseIds = currentResponses.map { it.id }.toSet()
            val newResponses = updatedResponses.filterNot { it.id in currentResponseIds }
            val timestamp = Instant.now()

            client.withTransaction { session ->
                collection.replaceByVersion(
                    session = session,
                    id = requestDocument.id,
                    expectedVersion = requestDocument.metadata.version,
                    document = updatedRequestDocument.withUpdatedMetadata(meta, timestamp),
                ) {
                    throw HttpRequestConcurrentModification(
                        serverUrl = request.serverUrl,
                        path = request.path,
                        type = request.type,
                    )
                }
                currentResponses.forEach { currentResponse ->
                    val updatedResponse = updatedResponsesById[currentResponse.id] ?: return@forEach
                    collection.replaceByVersion(
                        session = session,
                        id = currentResponse.id,
                        expectedVersion = currentResponse.metadata.version,
                        document = updatedResponse.withUpdatedMetadata(meta, timestamp),
                    ) {
                        throw HttpRequestConcurrentModification(
                            serverUrl = request.serverUrl,
                            path = request.path,
                            type = request.type,
                        )
                    }
                }
                newResponses.forEach { response ->
                    collection.insertOneOr(session, response) {
                        throw HttpRequestConcurrentModification(
                            serverUrl = request.serverUrl,
                            path = request.path,
                            type = request.type,
                        )
                    }
                }
                removedResponses.forEach { response ->
                    collection.deleteByVersion(
                        session = session,
                        id = response.id,
                        expectedVersion = response.metadata.version,
                    ) {
                        throw HttpRequestConcurrentModification(
                            serverUrl = request.serverUrl,
                            path = request.path,
                            type = request.type,
                        )
                    }
                }
                updatedMocks.forEach { mock ->
                    collection.replaceByVersion(
                        session = session,
                        id = mock.id,
                        expectedVersion = mock.metadata.version,
                        document = mock.withUpdatedMetadata(meta, timestamp),
                    ) {
                        throw HttpRequestConcurrentModification(
                            serverUrl = request.serverUrl,
                            path = request.path,
                            type = request.type,
                        )
                    }
                }
            }
            updatedRequestDocument.toDomain(updatedResponses)
        }
    }

    /**
     * Deletes an HTTP request and its responses when no mocks depend on them.
     *
     * @param request HTTP request business key.
     * @param meta MongoDB storage metadata.
     * @return deleted HTTP request or a typed dependency, access or storage error.
     */
    override suspend fun deleteHttpRequest(
        request: DeleteHttpRequest,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeleteHttpRequestStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.serverUrl, meta)
            val documents = collection.documents(meta.teamId)
            val requestDocument = findHttpRequestDocument(
                documents = documents,
                serverId = serverDocument.id,
                serverUrl = request.serverUrl,
                path = request.path,
                type = request.type,
            )
            val responses = documents.filterIsInstance<SaaSMongoHttpResponseDto>()
                .filter { it.requestId == requestDocument.id }
            val responseIds = responses.map { it.id }.toSet()
            val hasMocks = documents.filterIsInstance<SaaSMongoMockDto>()
                .any { it.responseId in responseIds }
            if (hasMocks) {
                throw HttpRequestHasMocksException(
                    serverUrl = request.serverUrl,
                    path = request.path,
                    type = request.type,
                )
            }

            client.withTransaction { session ->
                collection.replaceByVersion(
                    session = session,
                    id = serverDocument.id,
                    expectedVersion = serverDocument.metadata.version,
                    document = serverDocument.withUpdatedMetadata(meta, Instant.now()),
                ) {
                    throw ServerConcurrentModification(request.serverUrl)
                }
                responses.forEach { response ->
                    collection.deleteByVersion(
                        session = session,
                        id = response.id,
                        expectedVersion = response.metadata.version,
                    ) {
                        throw HttpRequestConcurrentModification(
                            serverUrl = request.serverUrl,
                            path = request.path,
                            type = request.type,
                        )
                    }
                }
                collection.deleteByVersion(
                    session = session,
                    id = requestDocument.id,
                    expectedVersion = requestDocument.metadata.version,
                ) {
                    throw HttpRequestConcurrentModification(
                        serverUrl = request.serverUrl,
                        path = request.path,
                        type = request.type,
                    )
                }
            }
            requestDocument.toDomain(responses)
        }
    }

    /**
     * Deactivates an HTTP request and cascades inactive status to all child mocks.
     *
     * @param request HTTP request business key.
     * @param meta MongoDB storage metadata.
     * @return inactive HTTP request or a typed access, concurrency or storage error.
     */
    override suspend fun deactivateHttpRequest(
        request: DeactivateHttpRequest,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<ParsedApiRequest.Http, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeactivateHttpRequestStorageException(exception)
            },
        ) {
            val serverDocument = manuallyManagedServer(request.serverUrl, meta)
            val documents = collection.documents(meta.teamId)
            val requestDocument = findHttpRequestDocument(
                documents = documents,
                serverId = serverDocument.id,
                serverUrl = request.serverUrl,
                path = request.path,
                type = request.type,
            )
            val responses = documents.filterIsInstance<SaaSMongoHttpResponseDto>()
                .filter { it.requestId == requestDocument.id }
            val responseIds = responses.map { it.id }.toSet()
            val mocks = documents.filterIsInstance<SaaSMongoMockDto>()
                .filter { it.responseId in responseIds }
            val deactivatedRequest = requestDocument.toDomain(responses)
                .applyHttpRequestDeactivateStatusPolicy()
            val updatedRequestDocument = requestDocument.copy(status = deactivatedRequest.status.toDto())
            val updatedMocks = mocks.mapNotNull { mock ->
                val deactivation = DeactivateMock(
                    mockId = mock.mockId,
                    responseId = mock.responseId.toHexString(),
                    version = mock.metadata.version,
                ).applyDeactivateStatusPolicy()
                val lifecycle = deactivation.lifecycle.toDto()
                if (mock.status.lifecycle == lifecycle) {
                    null
                } else {
                    mock.copy(status = mock.status.copy(lifecycle = lifecycle))
                }
            }

            if (updatedRequestDocument != requestDocument || updatedMocks.isNotEmpty()) {
                val timestamp = Instant.now()
                client.withTransaction { session ->
                    if (updatedRequestDocument != requestDocument) {
                        collection.replaceByVersion(
                            session = session,
                            id = requestDocument.id,
                            expectedVersion = requestDocument.metadata.version,
                            document = updatedRequestDocument.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw HttpRequestConcurrentModification(
                                serverUrl = request.serverUrl,
                                path = request.path,
                                type = request.type,
                            )
                        }
                    }
                    responses.forEach { response ->
                        collection.replaceByVersion(
                            session = session,
                            id = response.id,
                            expectedVersion = response.metadata.version,
                            document = response.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw HttpRequestConcurrentModification(
                                serverUrl = request.serverUrl,
                                path = request.path,
                                type = request.type,
                            )
                        }
                    }
                    updatedMocks.forEach { mock ->
                        collection.replaceByVersion(
                            session = session,
                            id = mock.id,
                            expectedVersion = mock.metadata.version,
                            document = mock.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw HttpRequestConcurrentModification(
                                serverUrl = request.serverUrl,
                                path = request.path,
                                type = request.type,
                            )
                        }
                    }
                }
            }
            deactivatedRequest
        }
    }

    /**
     * Validates and atomically adds a mock linked to the current response version.
     *
     * @param request data required to create the mock.
     * @param meta MongoDB storage metadata.
     * @return added mock or a typed validation, uniqueness, concurrency or storage error.
     */
    override suspend fun addMock(
        request: AddMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException ?: AddMockStorageException(exception)
            },
        ) {
            val mock = AutomatonGrabberMock(
                id = request.id,
                name = request.name,
                description = request.description,
                responseData = request.responseData,
                responseId = request.responseId,
                version = INITIAL_VERSION,
            )
            val responseId = objectId(responseId = mock.responseId, mockId = mock.id)
            val responseDocument = collection.response(
                responseId = responseId,
                teamId = meta.teamId,
                mockId = mock.id,
            )
            mock.ensureValidResponse(responseDocument.toResponseData())
            val addedMock = mock.applyAddStatusPolicy()
            val document = SaaSMongoMockDto(
                id = ObjectId(),
                metadata = createNodeMetadata(meta),
                mockId = addedMock.id,
                name = addedMock.name,
                description = addedMock.description,
                responseId = responseDocument.id,
                headers = addedMock.responseData.headers,
                body = addedMock.responseData.body?.toDto(),
                status = addedMock.status.toDto(),
            )
            client.withTransaction { session ->
                collection.replaceByVersion(
                    session = session,
                    id = responseDocument.id,
                    expectedVersion = responseDocument.metadata.version,
                    document = responseDocument.withUpdatedMetadata(meta, Instant.now()),
                ) {
                    throw ResponseConcurrentModification(
                        mockId = mock.id,
                        responseId = mock.responseId,
                    )
                }
                try {
                    collection.insertOne(session, document)
                } catch (exception: MongoWriteException) {
                    throw DuplicateMockIdException(mock.id, exception)
                }
            }
            addedMock
        }
    }

    /**
     * Validates and atomically updates a mock pinned to the current mock and response versions.
     *
     * @param request mock identifiers, expected version and new mutable content.
     * @param meta MongoDB storage metadata.
     * @return updated mock or a typed validation, concurrency or storage error.
     */
    override suspend fun updateMock(
        request: UpdateMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: UpdateMockStorageException(exception)
            },
        ) {
            val responseId = objectId(responseId = request.responseId, mockId = request.mockId)
            val mockDocument = collection.mock(
                teamId = meta.teamId,
                mockId = request.mockId,
                responseId = responseId,
            )
            val responseDocument = collection.response(
                responseId = responseId,
                teamId = meta.teamId,
                mockId = request.mockId,
            )
            val mock = AutomatonGrabberMock(
                id = request.mockId,
                name = request.name,
                description = request.description,
                responseData = request.responseData,
                responseId = request.responseId,
                version = request.version,
            )
            mock.ensureValidResponse(responseDocument.toResponseData())
            val updatedMock = mock.applyUpdateStatusPolicy(current = mockDocument.toDomain())
            val timestamp = Instant.now()
            val updatedDocument = mockDocument.copy(
                name = updatedMock.name,
                description = updatedMock.description,
                headers = updatedMock.responseData.headers,
                body = updatedMock.responseData.body?.toDto(),
                status = updatedMock.status.toDto(),
            )
            client.withTransaction { session ->
                collection.replaceByVersion(
                    session = session,
                    id = responseDocument.id,
                    expectedVersion = responseDocument.metadata.version,
                    document = responseDocument.withUpdatedMetadata(meta, timestamp),
                ) {
                    throw ResponseConcurrentModification(
                        mockId = request.mockId,
                        responseId = request.responseId,
                    )
                }
                collection.replaceByVersion(
                    session = session,
                    id = mockDocument.id,
                    expectedVersion = request.version,
                    document = updatedDocument.withUpdatedMetadata(meta, timestamp),
                ) {
                    throw MockConcurrentModification(
                        mockId = request.mockId,
                        responseId = request.responseId,
                    )
                }
            }
            updatedMock.copy(version = request.version + 1)
        }
    }

    /**
     * Applies the deactivation policy through one atomic update pinned to the caller's version.
     *
     * @param request mock identifiers and the version expected by the caller.
     * @param meta MongoDB storage metadata.
     * @return deactivated mock or a typed lookup, concurrency or storage error.
     */
    override suspend fun deactivateMock(
        request: DeactivateMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeactivateMockStorageException(exception)
            },
        ) {
            val responseId = objectId(responseId = request.responseId, mockId = request.mockId)
            val deactivation = request.applyDeactivateStatusPolicy()
            val deactivatedDocument = collection.findOneAndUpdate(
                Filters.and(
                    Filters.eq("metadata.teamId", meta.teamId),
                    Filters.eq("nodeType", MOCK_NODE),
                    Filters.eq("mockId", request.mockId),
                    Filters.eq("responseId", responseId),
                    Filters.eq("metadata.version", request.version),
                ),
                Updates.combine(
                    Updates.set("status.lifecycle", deactivation.lifecycle.toDto().name),
                    Updates.set("metadata.updatedBy", meta.actor.toDto().toBsonDocument()),
                    Updates.set("metadata.updatedAt", Instant.now()),
                    Updates.set("metadata.sourceRevision", meta.sourceRevision),
                    Updates.inc("metadata.version", 1),
                ),
                FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER),
            ) as? SaaSMongoMockDto
            if (deactivatedDocument == null) {
                collection.mock(teamId = meta.teamId, mockId = request.mockId, responseId = responseId)
                throw MockConcurrentModification(
                    mockId = request.mockId,
                    responseId = request.responseId,
                )
            }
            deactivatedDocument.toDomain()
        }
    }

    /**
     * Atomically deletes a mock pinned to its parent response and the caller's version.
     *
     * @param request mock identifiers and the version expected by the caller.
     * @param meta MongoDB storage metadata.
     * @return deleted mock or a typed lookup, concurrency or storage error.
     */
    override suspend fun deleteMock(
        request: DeleteMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberException
                    ?: DeleteMockStorageException(exception)
            },
        ) {
            val responseId = objectId(responseId = request.responseId, mockId = request.mockId)
            val deletedDocument = collection.findOneAndDelete(
                Filters.and(
                    Filters.eq("metadata.teamId", meta.teamId),
                    Filters.eq("nodeType", MOCK_NODE),
                    Filters.eq("mockId", request.mockId),
                    Filters.eq("responseId", responseId),
                    Filters.eq("metadata.version", request.version),
                ),
            ) as? SaaSMongoMockDto
            if (deletedDocument == null) {
                collection.mock(teamId = meta.teamId, mockId = request.mockId, responseId = responseId)
                throw MockConcurrentModification(
                    mockId = request.mockId,
                    responseId = request.responseId,
                )
            }
            deletedDocument.toDomain()
        }
    }

    /**
     * Applies insert, CAS replacement and CAS delete operations inside the current transaction.
     *
     * @param session session owning the transaction.
     * @param operations operations produced from the domain diff.
     * @param meta operation execution metadata.
     * @return Unit after every operation succeeds.
     */
    private suspend fun applySyncOperations(
        session: ClientSession,
        operations: List<SaaSMongoSyncOperation>,
        meta: SaaSMongoStorageMeta,
    ) {
        val timestamp = Instant.now()
        operations.forEach { operation ->
            try {
                when (operation) {
                    is SaaSMongoSyncOperation.Insert -> collection.insertOne(session, operation.document)
                    is SaaSMongoSyncOperation.Update -> collection.replaceByVersion(
                        session = session,
                        id = operation.id,
                        expectedVersion = operation.expectedVersion,
                        document = operation.document.withUpdatedMetadata(meta, timestamp),
                    ) {
                        throw SyncConflictException(
                            node = operation.node,
                            expectedVersion = operation.expectedVersion,
                            reason = "Node was changed or deleted concurrently",
                        )
                    }
                    is SaaSMongoSyncOperation.UpdateMocks -> operation.documents.forEach { document ->

                        collection.replaceByVersion(
                            session = session,
                            id = document.id,
                            expectedVersion = document.metadata.version,
                            document = document.withUpdatedMetadata(meta, timestamp),
                        ) {
                            throw SyncConflictException(
                                node = operation.node,
                                expectedVersion = document.metadata.version,
                                reason = "Mock was changed or deleted concurrently",
                            )
                        }
                    }
                    is SaaSMongoSyncOperation.Delete -> collection.deleteByVersion(
                        session = session,
                        id = operation.id,
                        expectedVersion = operation.expectedVersion,
                    ) {
                        throw SyncConflictException(
                            node = operation.node,
                            expectedVersion = operation.expectedVersion,
                            reason = "Node was changed or deleted concurrently",
                        )
                    }
                }
            } catch (exception: MongoWriteException) {
                throw SyncConflictException(
                    node = operation.node,
                    expectedVersion = operation.expectedVersion,
                    reason = exception.message,
                )
            }
        }
    }

    /**
     * Copies a DTO with incremented version and current audit metadata.
     *
     * @param meta operation execution metadata.
     * @param timestamp operation execution time.
     * @return DTO ready for CAS replacement.
     */
    private fun SaaSMongoNodeDto.withUpdatedMetadata(
        meta: SaaSMongoStorageMeta,
        timestamp: Instant,
    ): SaaSMongoNodeDto {
        val updatedMetadata = metadata.copy(
            updatedBy = meta.actor.toDto(),
            updatedAt = timestamp,
            version = metadata.version + 1,
            sourceRevision = meta.sourceRevision,
        )
        return when (this) {
            is SaaSMongoServerDto -> copy(metadata = updatedMetadata)
            is SaaSMongoHttpRequestDto -> copy(metadata = updatedMetadata)
            is SaaSMongoHttpResponseDto -> copy(metadata = updatedMetadata)
            is SaaSMongoMockDto -> copy(metadata = updatedMetadata)
        }
    }

    /**
     * Translates a domain diff into typed storage writes.
     *
     * @param diff changes between the current and desired domain trees.
     * @param desiredApi desired API state used as the source of inserted and updated content.
     * @param currentDocuments current managed storage snapshot.
     * @param allDocuments complete team snapshot, including dependent mocks.
     * @param meta operation execution metadata.
     * @return insert, CAS replacement and CAS delete operations.
     */
    private fun createWriteOperations(
        diff: AutomatonGrabberParsedApiDiff,
        desiredApi: AutomatonGrabberParsedApi,
        currentDocuments: List<SaaSMongoNodeDto>,
        allDocuments: List<SaaSMongoNodeDto>,
        meta: SaaSMongoStorageMeta,
    ): List<SaaSMongoSyncOperation> {
        val currentByKey = currentDocuments.associateBy { createNodeKey(it, currentDocuments) }
        val responsesByRequestId = allDocuments.filterIsInstance<SaaSMongoHttpResponseDto>().groupBy { it.requestId }
        val mocksByResponseId = allDocuments.filterIsInstance<SaaSMongoMockDto>().groupBy { it.responseId }
        val mocksByRequestId = responsesByRequestId.mapValues { (_, responses) ->
            responses.flatMap { response -> mocksByResponseId[response.id].orEmpty() }
        }
        val deactivatedRequestKeys = diff.changes.mapNotNull { change ->
            val node = change.node as? AutomatonGrabberNodeKey.HttpRequest ?: return@mapNotNull null
            if (change.type != AutomatonGrabberNodeChange.Type.REMOVED) return@mapNotNull null
            val request = currentByKey[node] as? SaaSMongoHttpRequestDto ?: return@mapNotNull null
            val action = request.status.toDomain().resolveRemovalStatusPolicy(
                hasMocks = mocksByRequestId[request.id].orEmpty().isNotEmpty(),
            )
            if (action == HttpRequestRemovalAction.DEACTIVATE) node else null
        }.toSet()
        val deactivatedServerUrls = deactivatedRequestKeys.map { it.serverUrl }.toSet()
        val mockGuardRequestIds = mutableSetOf<ObjectId>()
        val metadata = createNodeMetadata(meta)
        val operations = mutableListOf<SaaSMongoSyncOperation>()
        diff.changes.forEach { change ->
            when (val node = change.node) {
                is AutomatonGrabberNodeKey.Server -> {
                    val current = currentByKey[node]
                    when (change.type) {
                        AutomatonGrabberNodeChange.Type.ADDED -> {
                            val server = desiredApi.servers.first { it.url == node.url }
                            val tree = createTreeDtos(
                                AutomatonGrabberParsedApi(
                                    info = AutomatonGrabberParsedApi.Info(name = "", description = null),
                                    servers = listOf(server),
                                ),
                                meta,
                            ).single()
                            tree.nodes.forEach { document ->
                                operations += SaaSMongoSyncOperation.Insert(
                                    node = createNodeKey(document, tree.nodes),
                                    document = document,
                                )
                            }
                        }
                        AutomatonGrabberNodeChange.Type.UPDATED -> {
                            val server = desiredApi.servers.first { it.url == node.url }
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                document = (current as SaaSMongoServerDto).copy(
                                    name = server.name,
                                    url = server.url,
                                ),
                                changedFields = change.changedFields,
                            )
                        }
                        AutomatonGrabberNodeChange.Type.REMOVED -> if (node.url !in deactivatedServerUrls) {
                            operations += current!!.toDelete(node)
                        }
                    }
                }
                is AutomatonGrabberNodeKey.HttpRequest -> {
                    val current = currentByKey[node]
                    val currentServer = currentByKey[AutomatonGrabberNodeKey.Server(node.serverUrl)]
                    when (change.type) {
                        AutomatonGrabberNodeChange.Type.ADDED -> if (currentServer != null) {
                            val request = desiredApi.findRequest(node)
                            val documents = createHttpRequestDtos(
                                request = request,
                                serverId = currentServer.id,
                                metadata = metadata,
                            )
                            val treeDocuments = listOf(currentServer) + documents
                            documents.forEach { document ->
                                operations += SaaSMongoSyncOperation.Insert(
                                    node = createNodeKey(document, treeDocuments),
                                    document = document,
                                )
                            }
                        }
                        AutomatonGrabberNodeChange.Type.UPDATED -> {
                            val requestDocument = current as SaaSMongoHttpRequestDto
                            val request = desiredApi.findRequest(node)
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                document = requestDocument.copy(
                                    pathParameters = request.pathParameters.toDto(),
                                    description = request.description,
                                    requestData = request.requestData.toDto(),
                                ),
                                changedFields = change.changedFields,
                            )
                            addMockValidationOperation(operations, node, requestDocument, mocksByRequestId)
                            mockGuardRequestIds += requestDocument.id
                        }
                        AutomatonGrabberNodeChange.Type.REMOVED -> {
                            val requestDocument = current as SaaSMongoHttpRequestDto
                            val action = requestDocument.status.toDomain().resolveRemovalStatusPolicy(
                                hasMocks = mocksByRequestId[requestDocument.id].orEmpty().isNotEmpty(),
                            )
                            when (action) {
                                HttpRequestRemovalAction.DELETE -> operations += requestDocument.toDelete(node)
                                HttpRequestRemovalAction.DEACTIVATE -> {
                                    val requestChanged = requestDocument.status.toDomain() !=
                                        LifecycleStatus.INACTIVE
                                    if (requestChanged) {
                                        operations += SaaSMongoSyncOperation.Update(
                                            node = node,
                                            document = requestDocument.copy(
                                                status = LifecycleStatus.INACTIVE.toDto(),
                                            ),
                                            changedFields = setOf("status"),
                                        )
                                    }
                                    val mocksChanged = addMockValidationOperation(
                                        operations,
                                        node,
                                        requestDocument,
                                        mocksByRequestId,
                                    )
                                    if (requestChanged || mocksChanged) {
                                        mockGuardRequestIds += requestDocument.id
                                    }
                                }
                            }
                        }
                    }
                }
                is AutomatonGrabberNodeKey.Response -> {
                    val current = currentByKey[node]
                    val requestKey = AutomatonGrabberNodeKey.HttpRequest(node.serverUrl, node.requestType, node.path)
                    val currentRequest = currentByKey[requestKey]
                    when (change.type) {
                        AutomatonGrabberNodeChange.Type.ADDED -> if (currentRequest != null) {
                            val response = desiredApi.findRequest(requestKey).responseData.getValue(node.statusCode)
                            val document = createResponseDto(
                                id = ObjectId(),
                                requestId = currentRequest.id,
                                metadata = metadata,
                                statusCode = node.statusCode,
                                response = response,
                            )
                            operations += SaaSMongoSyncOperation.Insert(node = node, document = document)
                        }
                        AutomatonGrabberNodeChange.Type.UPDATED -> {
                            val response = desiredApi.findRequest(requestKey).responseData.getValue(node.statusCode)
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                document = (current as SaaSMongoHttpResponseDto).copy(
                                    description = response.description,
                                    headers = response.headers.map { it.toDto() },
                                    body = response.body?.toDto(),
                                ),
                                changedFields = change.changedFields,
                            )
                        }
                        AutomatonGrabberNodeChange.Type.REMOVED -> if (requestKey !in deactivatedRequestKeys) {
                            operations += current!!.toDelete(node)
                        }
                    }
                }
            }
        }
        addStructuralGuards(
            operations = operations,
            currentDocuments = currentDocuments,
            currentServers = currentDocuments.filterIsInstance<SaaSMongoServerDto>(),
            currentRequests = currentDocuments.filterIsInstance<SaaSMongoHttpRequestDto>(),
        )
        mockGuardRequestIds.forEach { requestId ->
            responsesByRequestId[requestId].orEmpty().forEach { response ->
                addStructuralGuard(operations, currentDocuments, response.id, "mocks")
            }
        }
        return operations.sortedBy { operation ->
            when {
                operation !is SaaSMongoSyncOperation.Delete -> 0
                operation.node is AutomatonGrabberNodeKey.Response -> 1
                operation.node is AutomatonGrabberNodeKey.HttpRequest -> 2
                else -> 3
            }
        }
    }

    /**
     * Adds CAS updates that mark dependent mocks as requiring validation.
     *
     * @param operations mutable synchronization plan.
     * @param node changed HTTP request business key.
     * @param request changed HTTP request DTO.
     * @param mocksByRequestId dependent mocks grouped by request identifier.
     * @return true when at least one mock status will change.
     */
    private fun addMockValidationOperation(
        operations: MutableList<SaaSMongoSyncOperation>,
        node: AutomatonGrabberNodeKey.HttpRequest,
        request: SaaSMongoHttpRequestDto,
        mocksByRequestId: Map<ObjectId, List<SaaSMongoMockDto>>,
    ): Boolean {
        val documents = mocksByRequestId[request.id].orEmpty().mapNotNull { mockDocument ->
            val updatedStatus = mockDocument.toDomain().applyRequestChangeStatusPolicy().status.toDto()
            if (updatedStatus == mockDocument.status) {
                null
            } else {
                mockDocument.copy(status = updatedStatus)
            }
        }
        if (documents.isEmpty()) return false
        operations += SaaSMongoSyncOperation.UpdateMocks(node = node, documents = documents)
        return true
    }

    /**
     * Finds a desired HTTP request by its domain business key.
     *
     * @param key request business key.
     * @return matching HTTP request.
     */
    private fun AutomatonGrabberParsedApi.findRequest(
        key: AutomatonGrabberNodeKey.HttpRequest,
    ): ParsedApiRequest.Http {
        return servers.first { it.url == key.serverUrl }.requests
            .filterIsInstance<ParsedApiRequest.Http>()
            .first { it.type == key.type && it.path == key.path }
    }

    /**
     * Creates a CAS delete for an existing DTO.
     *
     * @param node domain business key.
     * @return delete operation pinned to the snapshot version.
     */
    private fun SaaSMongoNodeDto.toDelete(node: AutomatonGrabberNodeKey): SaaSMongoSyncOperation.Delete {
        return SaaSMongoSyncOperation.Delete(
            node = node,
            id = id,
            expectedVersion = metadata.version,
        )
    }

    /**
     * Adds CAS writes for parents whose direct children are inserted or removed.
     *
     * @param operations mutable synchronization plan.
     * @param currentDocuments current team DTOs.
     * @param currentServers current managed servers.
     * @param currentRequests current managed requests.
     * @return Unit after structural guards are merged into the plan.
     */
    private fun addStructuralGuards(
        operations: MutableList<SaaSMongoSyncOperation>,
        currentDocuments: List<SaaSMongoNodeDto>,
        currentServers: List<SaaSMongoServerDto>,
        currentRequests: List<SaaSMongoHttpRequestDto>,
    ) {
        val serverIds = currentServers.map { it.id }.toSet()
        val requestIds = currentRequests.map { it.id }.toSet()
        val changedServerIds = operations.mapNotNull { operation ->
            if (operation.node !is AutomatonGrabberNodeKey.HttpRequest ||
                operation.changeType == AutomatonGrabberNodeChange.Type.UPDATED
            ) {
                return@mapNotNull null
            }
            when (operation) {
                is SaaSMongoSyncOperation.Insert ->
                    (operation.document as SaaSMongoHttpRequestDto).serverId
                is SaaSMongoSyncOperation.Delete -> currentDocuments
                    .filterIsInstance<SaaSMongoHttpRequestDto>()
                    .first { it.id == operation.id }
                    .serverId
                is SaaSMongoSyncOperation.Update,
                is SaaSMongoSyncOperation.UpdateMocks,
                -> null
            }
        }.filter { serverIds.contains(it) }
        val changedRequestIds = operations.mapNotNull { operation ->
            if (operation.node !is AutomatonGrabberNodeKey.Response ||
                operation.changeType == AutomatonGrabberNodeChange.Type.UPDATED
            ) {
                return@mapNotNull null
            }
            when (operation) {
                is SaaSMongoSyncOperation.Insert ->
                    (operation.document as SaaSMongoHttpResponseDto).requestId
                is SaaSMongoSyncOperation.Delete -> currentDocuments
                    .filterIsInstance<SaaSMongoHttpResponseDto>()
                    .first { it.id == operation.id }
                    .requestId
                is SaaSMongoSyncOperation.Update,
                is SaaSMongoSyncOperation.UpdateMocks,
                -> null
            }
        }.filter { requestIds.contains(it) }
        changedServerIds.distinct().forEach { id ->
            addStructuralGuard(operations, currentDocuments, id, "requests")
        }
        changedRequestIds.distinct().forEach { id ->
            addStructuralGuard(operations, currentDocuments, id, "responseData")
        }
    }

    /**
     * Merges a structural version increment into an existing update or appends a new one.
     *
     * @param operations mutable synchronization plan.
     * @param currentDocuments current team DTOs.
     * @param id parent document identifier.
     * @param changedField structural field represented by this guard.
     * @return Unit after the parent CAS operation is added or extended.
     */
    private fun addStructuralGuard(
        operations: MutableList<SaaSMongoSyncOperation>,
        currentDocuments: List<SaaSMongoNodeDto>,
        id: ObjectId,
        changedField: String,
    ) {
        if (operations.any { it is SaaSMongoSyncOperation.Delete && it.id == id }) {
            return
        }
        val updateIndex = operations.indexOfFirst { it is SaaSMongoSyncOperation.Update && it.id == id }
        if (updateIndex >= 0) {
            val update = operations[updateIndex] as SaaSMongoSyncOperation.Update
            operations[updateIndex] = update.copy(changedFields = update.changedFields + changedField)
            return
        }
        val current = currentDocuments.first { it.id == id }
        operations += SaaSMongoSyncOperation.Update(
            node = createNodeKey(current, currentDocuments),
            document = current,
            changedFields = setOf(changedField),
        )
    }

    /**
     * Creates a public business key for a stored or desired DTO.
     *
     * @param document node DTO.
     * @param documents tree used to resolve parent identifiers.
     * @return business key of the node.
     */
    private fun createNodeKey(
        document: SaaSMongoNodeDto,
        documents: List<SaaSMongoNodeDto>,
    ): AutomatonGrabberNodeKey {
        return when (document) {
            is SaaSMongoServerDto -> AutomatonGrabberNodeKey.Server(url = document.url)
            is SaaSMongoHttpRequestDto -> {
                val server = documents.filterIsInstance<SaaSMongoServerDto>()
                    .first { it.id == document.serverId }
                AutomatonGrabberNodeKey.HttpRequest(
                    serverUrl = server.url,
                    type = document.type.toDomain(),
                    path = document.path,
                )
            }
            is SaaSMongoHttpResponseDto -> {
                val request = documents.filterIsInstance<SaaSMongoHttpRequestDto>()
                    .first { it.id == document.requestId }
                val server = documents.filterIsInstance<SaaSMongoServerDto>()
                    .first { it.id == request.serverId }
                AutomatonGrabberNodeKey.Response(
                    serverUrl = server.url,
                    requestType = request.type.toDomain(),
                    path = request.path,
                    statusCode = document.statusCode,
                )
            }
            is SaaSMongoMockDto -> throw IllegalArgumentException("Mock does not have an API node key")
        }
    }

    /**
     * Checks whether the actor owns management of the DTO.
     *
     * @param document stored node DTO.
     * @param meta operation execution metadata.
     * @return true when synchronization may change this node.
     */
    private fun isManaged(document: SaaSMongoNodeDto, meta: SaaSMongoStorageMeta): Boolean {
        val management = document.metadata.management
        return when (val actor = meta.actor) {
            is SaaSActorMeta.User -> management is SaaSManagementMetaDto.ManualDto
            is SaaSActorMeta.Integration ->
                management is SaaSManagementMetaDto.IntegrationDto && management.integrationId == actor.id
        }
    }

    /**
     * Resolves a manually managed server available for user operations in the same team.
     *
     * @param serverUrl server URL business key.
     * @param meta operation execution metadata.
     * @return manually managed server owned by the user's team.
     */
    private suspend fun manuallyManagedServer(
        serverUrl: String,
        meta: SaaSMongoStorageMeta,
    ): SaaSMongoServerDto {
        val serverDocuments = collection.servers(serverUrl)
        // TODO разрешать смежным командам только после появления отдельной политики сервера.
        val serverDocument = serverDocuments.firstOrNull { it.metadata.teamId == meta.teamId }
            ?: throw TeamAccessDenied(serverUrl)
        if (meta.actor !is SaaSActorMeta.User) {
            throw UserActorRequired(serverUrl)
        }
        if (serverDocument.metadata.management !is SaaSManagementMetaDto.ManualDto) {
            throw ServerManagedByIntegration(serverUrl)
        }
        return serverDocument
    }

    /**
     * Finds an HTTP request DTO by its complete business key.
     *
     * @param documents current team snapshot.
     * @param serverId parent server identifier.
     * @param serverUrl parent server URL used in errors.
     * @param path HTTP request path.
     * @param type HTTP request method.
     * @return matching HTTP request DTO.
     */
    private fun findHttpRequestDocument(
        documents: List<SaaSMongoNodeDto>,
        serverId: ObjectId,
        serverUrl: String,
        path: String,
        type: HttpRequestType,
    ): SaaSMongoHttpRequestDto {
        return documents.filterIsInstance<SaaSMongoHttpRequestDto>()
            .firstOrNull { document ->
                document.serverId == serverId && document.path == path && document.type == type.toDto()
            }
            ?: throw HttpRequestNotFound(serverUrl, path, type)
    }

    /**
     * Creates initial metadata shared by all nodes of the new tree.
     *
     * @param meta operation execution metadata.
     * @return metadata for newly created nodes.
     */
    private fun createNodeMetadata(meta: SaaSMongoStorageMeta): SaaSMongoNodeMetadataDto {
        val timestamp = Instant.now()
        return SaaSMongoNodeMetadataDto(
            teamId = meta.teamId,
            management = when (val actor = meta.actor) {
                is SaaSActorMeta.User -> SaaSManagementMetaDto.ManualDto
                is SaaSActorMeta.Integration -> SaaSManagementMetaDto.IntegrationDto(actor.id)
            },
            createdBy = meta.actor.toDto(),
            createdAt = timestamp,
            updatedBy = meta.actor.toDto(),
            updatedAt = timestamp,
            version = INITIAL_VERSION,
            sourceRevision = meta.sourceRevision,
        )
    }

    /**
     * Converts public actor metadata into its persistence representation.
     *
     * @return serializable actor DTO.
     */
    private fun SaaSActorMeta.toDto(): SaaSActorDto {
        return when (this) {
            is SaaSActorMeta.User -> SaaSActorDto.UserDto(id)
            is SaaSActorMeta.Integration -> SaaSActorDto.IntegrationDto(id)
        }
    }

    /**
     * Converts an actor to a BSON value with the discriminator required for polymorphic decoding.
     *
     * @return actor BSON document suitable for a partial MongoDB update.
     */
    private fun SaaSActorDto.toBsonDocument(): BsonDocument {
        val serialName = when (this) {
            is SaaSActorDto.UserDto -> SaaSActorDto.UserDto.serializer().descriptor.serialName
            is SaaSActorDto.IntegrationDto -> SaaSActorDto.IntegrationDto.serializer().descriptor.serialName
        }
        return BsonDocument("id", BsonString(id)).append("_t", BsonString(serialName))
    }

    /**
     * Creates independent server DTOs and all their descendant nodes.
     *
     * @param request parsed API specification.
     * @param meta operation execution metadata.
     * @return server trees with DTOs linked by parent identifiers.
     */
    private fun createTreeDtos(
        request: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta,
    ): List<SaaSMongoTreeDto> {
        val metadata = createNodeMetadata(meta)
        return request.servers.map { server ->
            val serverId = ObjectId()
            val documents = mutableListOf<SaaSMongoNodeDto>()
            documents += SaaSMongoServerDto(
                id = serverId,
                metadata = metadata,
                name = server.name,
                url = server.url,
            )
            server.requests.forEach { parsedRequest ->
                when (parsedRequest) {
                    is ParsedApiRequest.Http -> documents += createHttpRequestDtos(
                        request = parsedRequest,
                        serverId = serverId,
                        metadata = metadata,
                    )
                }
            }
            SaaSMongoTreeDto(url = server.url, nodes = documents)
        }
    }

    /**
     * Creates an HTTP request DTO and its response child DTOs.
     *
     * @param request HTTP request representation.
     * @param serverId identifier of the parent server DTO.
     * @param metadata metadata assigned to the new nodes.
     * @return request DTO followed by response DTOs.
     */
    private fun createHttpRequestDtos(
        request: ParsedApiRequest.Http,
        serverId: ObjectId,
        metadata: SaaSMongoNodeMetadataDto,
    ): List<SaaSMongoNodeDto> {
        val addedRequest = request.applyAddStatusPolicy()
        val requestId = ObjectId()
        val requestDocument = SaaSMongoHttpRequestDto(
            id = requestId,
            serverId = serverId,
            metadata = metadata,
            path = addedRequest.path,
            pathParameters = addedRequest.pathParameters.toDto(),
            type = addedRequest.type.toDto(),
            description = addedRequest.description,
            requestData = addedRequest.requestData.toDto(),
            status = addedRequest.status.toDto(),
        )
        val responseDocuments = addedRequest.responseData.map { (statusCode, response) ->
            createResponseDto(
                id = ObjectId(),
                requestId = requestId,
                metadata = metadata,
                statusCode = statusCode,
                response = response,
            )
        }
        return listOf(requestDocument) + responseDocuments
    }

    /**
     * Closes the MongoDB client.
     *
     * @return Unit after the client is closed.
     */
    override fun close() {
        client.close()
    }

    internal companion object {
        const val SERVER_NODE = "server"
        const val HTTP_REQUEST_NODE = "http_request"
        const val RESPONSE_NODE = "http_response"
        const val MOCK_NODE = "mock"
        const val INITIAL_VERSION = 1L
    }
}
