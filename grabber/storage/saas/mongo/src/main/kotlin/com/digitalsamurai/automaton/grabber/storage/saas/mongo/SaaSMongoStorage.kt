package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberAddMockException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberGetApiException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberResult
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberSyncException
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberUpdateMockException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.validateAgainst
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.representation.parsedapi.compare
import com.digitalsamurai.automaton.grabber.representation.runCatching
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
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
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.kotlin.client.coroutine.ClientSession
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.bson.types.ObjectId
import java.time.Instant

internal class SaaSMongoStorage(
    private val client: MongoClient,
    private val collection: MongoCollection<SaaSMongoNodeDto>,
) : AutomatonGrabberStorage<SaaSMongoStorageMeta>, AutoCloseable {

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
    ): AutomatonGrabberResult<AutomatonGrabberParsedApi, AutomatonGrabberGetApiException> {
        return runCatching(errorMapper = { AutomatonGrabberGetApiException.Storage(it) }) {
            val documents = collection.find(Filters.eq("metadata.teamId", meta.teamId)).toList()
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
                        val responseData = documents
                            .filterIsInstance<SaaSMongoHttpResponseDto>()
                            .filter { it.requestId == requestDocument.id }
                            .sortedBy { it.statusCode }
                            .associate { responseDocument ->
                                responseDocument.statusCode to ResponseData(
                                    description = responseDocument.description,
                                    headers = responseDocument.headers.map { it.toDomain() },
                                    body = responseDocument.body?.toDomain(),
                                    id = responseDocument.id.toHexString(),
                                )
                            }
                        ParsedApiRequest.Http(
                            path = requestDocument.path,
                            pathParameters = requestDocument.pathParameters.toDomain(),
                            type = requestDocument.type.toDomain(),
                            description = requestDocument.description,
                            requestData = requestDocument.requestData.toDomain(),
                            responseData = responseData,
                        )
                    }
                AutomatonGrabberParsedApi.Server(
                    name = serverDocument.name,
                    url = serverDocument.url,
                    requests = requests,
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
     * @param request desired API specification.
     * @param meta MongoDB storage metadata.
     * @return applied domain diff or a typed synchronization error.
     */
    override suspend fun syncApi(
        request: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberParsedApiDiff, AutomatonGrabberSyncException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberSyncException
                    ?: AutomatonGrabberSyncException.Storage(exception)
            },
        ) {
            val currentDocuments = collection.find(Filters.eq("metadata.teamId", meta.teamId)).toList()
            val managedDocuments = currentDocuments.filter { it !is SaaSMongoMockDto && isManaged(it, meta) }
            val diff = toParsedApi(managedDocuments).compare(request)
            val operations = createWriteOperations(diff, request, managedDocuments, meta)
            if (operations.isNotEmpty()) {
                client.startSession().use { session ->
                    session.startTransaction()
                    try {
                        applySyncOperations(session, operations, meta)
                        session.commitTransaction()
                    } catch (exception: Throwable) {
                        session.abortTransaction()
                        throw exception
                    }
                }
            }
            diff
        }
    }

    /**
     * Validates and atomically adds a mock linked to the current response version.
     *
     * @param mock mock with concrete response values.
     * @param meta MongoDB storage metadata.
     * @return added mock or a typed validation, uniqueness, concurrency or storage error.
     */
    override suspend fun addMock(
        mock: AutomatonGrabberMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberAddMockException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberAddMockException
                    ?: AutomatonGrabberAddMockException.Storage(exception)
            },
        ) {
            val responseId = try {
                ObjectId(mock.responseId)
            } catch (_: IllegalArgumentException) {
                throw AutomatonGrabberAddMockException.ResponseNotFound(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = listOf("Response identifier is invalid"),
                )
            }
            val responseDocument = collection.find(
                Filters.and(
                    Filters.eq("_id", responseId),
                    Filters.eq("metadata.teamId", meta.teamId),
                    Filters.eq("nodeType", RESPONSE_NODE),
                ),
            ).toList().firstOrNull() as? SaaSMongoHttpResponseDto
                ?: throw AutomatonGrabberAddMockException.ResponseNotFound(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = listOf("Response is not present in the current API"),
                )
            val responseData = ResponseData(
                description = responseDocument.description,
                headers = responseDocument.headers.map { it.toDomain() },
                body = responseDocument.body?.toDomain(),
            )
            val validationErrors = mock.validateAgainst(responseData)
            if (validationErrors.isNotEmpty()) {
                throw AutomatonGrabberAddMockException.InvalidResponse(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = validationErrors,
                )
            }
            val document = SaaSMongoMockDto(
                id = ObjectId(),
                metadata = createNodeMetadata(meta),
                mockId = mock.id,
                name = mock.name,
                description = mock.description,
                responseId = responseDocument.id,
                headers = mock.responseData.headers,
                body = mock.responseData.body?.toDto(),
            )
            client.startSession().use { session ->
                session.startTransaction()
                try {
                    val updateResult = collection.replaceOne(
                        session,
                        Filters.and(
                            Filters.eq("_id", responseDocument.id),
                            Filters.eq("metadata.version", responseDocument.metadata.version),
                        ),
                        responseDocument.withUpdatedMetadata(meta, Instant.now()),
                    )
                    if (updateResult.matchedCount == 0L) {
                        throw AutomatonGrabberAddMockException.ResponseConcurrentModification(
                            mockId = mock.id,
                            responseId = mock.responseId,
                        )
                    }
                    try {
                        collection.insertOne(session, document)
                    } catch (exception: MongoWriteException) {
                        throw AutomatonGrabberAddMockException.DuplicateId(mock.id, exception)
                    }
                    session.commitTransaction()
                } catch (exception: Throwable) {
                    session.abortTransaction()
                    throw exception
                }
            }
            mock
        }
    }

    /**
     * Validates and atomically updates a mock pinned to the current mock and response versions.
     *
     * @param mock existing mock identifiers and new mutable content.
     * @param meta MongoDB storage metadata.
     * @return updated mock or a typed validation, concurrency or storage error.
     */
    override suspend fun updateMock(
        mock: AutomatonGrabberMock,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberResult<AutomatonGrabberMock, AutomatonGrabberUpdateMockException> {
        return runCatching(
            errorMapper = { exception ->
                exception as? AutomatonGrabberUpdateMockException
                    ?: AutomatonGrabberUpdateMockException.Storage(exception)
            },
        ) {
            val responseId = try {
                ObjectId(mock.responseId)
            } catch (_: IllegalArgumentException) {
                throw AutomatonGrabberUpdateMockException.ResponseNotFound(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = listOf("Response identifier is invalid"),
                )
            }
            val mockDocument = collection.find(
                Filters.and(
                    Filters.eq("metadata.teamId", meta.teamId),
                    Filters.eq("nodeType", MOCK_NODE),
                    Filters.eq("mockId", mock.id),
                    Filters.eq("responseId", responseId),
                ),
            ).toList().firstOrNull() as? SaaSMongoMockDto
                ?: throw AutomatonGrabberUpdateMockException.MockNotFound(
                    mockId = mock.id,
                    responseId = mock.responseId,
                )
            val responseDocument = collection.find(
                Filters.and(
                    Filters.eq("_id", responseId),
                    Filters.eq("metadata.teamId", meta.teamId),
                    Filters.eq("nodeType", RESPONSE_NODE),
                ),
            ).toList().firstOrNull() as? SaaSMongoHttpResponseDto
                ?: throw AutomatonGrabberUpdateMockException.ResponseNotFound(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = listOf("Response is not present in the current API"),
                )
            val responseData = ResponseData(
                description = responseDocument.description,
                headers = responseDocument.headers.map { it.toDomain() },
                body = responseDocument.body?.toDomain(),
            )
            val validationErrors = mock.validateAgainst(responseData)
            if (validationErrors.isNotEmpty()) {
                throw AutomatonGrabberUpdateMockException.InvalidResponse(
                    mockId = mock.id,
                    responseId = mock.responseId,
                    details = validationErrors,
                )
            }
            val timestamp = Instant.now()
            val updatedDocument = mockDocument.copy(
                name = mock.name,
                description = mock.description,
                headers = mock.responseData.headers,
                body = mock.responseData.body?.toDto(),
            )
            client.startSession().use { session ->
                session.startTransaction()
                try {
                    val responseUpdateResult = collection.replaceOne(
                        session,
                        Filters.and(
                            Filters.eq("_id", responseDocument.id),
                            Filters.eq("metadata.version", responseDocument.metadata.version),
                        ),
                        responseDocument.withUpdatedMetadata(meta, timestamp),
                    )
                    if (responseUpdateResult.matchedCount == 0L) {
                        throw AutomatonGrabberUpdateMockException.ResponseConcurrentModification(
                            mockId = mock.id,
                            responseId = mock.responseId,
                        )
                    }
                    val mockUpdateResult = collection.replaceOne(
                        session,
                        Filters.and(
                            Filters.eq("_id", mockDocument.id),
                            Filters.eq("metadata.version", mockDocument.metadata.version),
                        ),
                        updatedDocument.withUpdatedMetadata(meta, timestamp),
                    )
                    if (mockUpdateResult.matchedCount == 0L) {
                        throw AutomatonGrabberUpdateMockException.MockConcurrentModification(
                            mockId = mock.id,
                            responseId = mock.responseId,
                        )
                    }
                    session.commitTransaction()
                } catch (exception: Throwable) {
                    session.abortTransaction()
                    throw exception
                }
            }
            mock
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
                    is SaaSMongoSyncOperation.Update -> {
                        val result = collection.replaceOne(
                            session,
                            Filters.and(
                                Filters.eq("_id", operation.id),
                                Filters.eq("metadata.version", operation.expectedVersion),
                            ),
                            operation.document.withUpdatedMetadata(meta, timestamp),
                        )
                        if (result.matchedCount == 0L) {
                            throw AutomatonGrabberSyncException.Conflict(
                                node = operation.node,
                                expectedVersion = operation.expectedVersion,
                                reason = "Node was changed or deleted concurrently",
                            )
                        }
                    }
                    is SaaSMongoSyncOperation.Delete -> {
                        val result = collection.deleteOne(
                            session,
                            Filters.and(
                                Filters.eq("_id", operation.id),
                                Filters.eq("metadata.version", operation.expectedVersion),
                            ),
                        )
                        if (result.deletedCount == 0L) {
                            throw AutomatonGrabberSyncException.Conflict(
                                node = operation.node,
                                expectedVersion = operation.expectedVersion,
                                reason = "Node was changed or deleted concurrently",
                            )
                        }
                    }
                }
            } catch (exception: MongoWriteException) {
                throw AutomatonGrabberSyncException.Conflict(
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
     * @param meta operation execution metadata.
     * @return insert, CAS replacement and CAS delete operations.
     */
    private fun createWriteOperations(
        diff: AutomatonGrabberParsedApiDiff,
        desiredApi: AutomatonGrabberParsedApi,
        currentDocuments: List<SaaSMongoNodeDto>,
        meta: SaaSMongoStorageMeta,
    ): List<SaaSMongoSyncOperation> {
        val currentByKey = currentDocuments.associateBy { createNodeKey(it, currentDocuments) }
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
                        AutomatonGrabberNodeChange.Type.REMOVED -> operations += current!!.toDelete(node)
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
                            val request = desiredApi.findRequest(node)
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                document = (current as SaaSMongoHttpRequestDto).copy(
                                    pathParameters = request.pathParameters.toDto(),
                                    description = request.description,
                                    requestData = request.requestData.toDto(),
                                ),
                                changedFields = change.changedFields,
                            )
                        }
                        AutomatonGrabberNodeChange.Type.REMOVED -> operations += current!!.toDelete(node)
                    }
                }
                is AutomatonGrabberNodeKey.Response -> {
                    val current = currentByKey[node]
                    val requestKey = AutomatonGrabberNodeKey.HttpRequest(node.serverUrl, node.requestType, node.path)
                    val currentRequest = currentByKey[requestKey]
                    when (change.type) {
                        AutomatonGrabberNodeChange.Type.ADDED -> if (currentRequest != null) {
                            val response = desiredApi.findRequest(requestKey).responseData.getValue(node.statusCode)
                            val document = SaaSMongoHttpResponseDto(
                                id = ObjectId(),
                                requestId = currentRequest.id,
                                metadata = metadata,
                                statusCode = node.statusCode,
                                description = response.description,
                                headers = response.headers.map { it.toDto() },
                                body = response.body?.toDto(),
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
                        AutomatonGrabberNodeChange.Type.REMOVED -> operations += current!!.toDelete(node)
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
                is SaaSMongoSyncOperation.Update -> null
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
                is SaaSMongoSyncOperation.Update -> null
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
        val requestId = ObjectId()
        val requestDocument = SaaSMongoHttpRequestDto(
            id = requestId,
            serverId = serverId,
            metadata = metadata,
            path = request.path,
            pathParameters = request.pathParameters.toDto(),
            type = request.type.toDto(),
            description = request.description,
            requestData = request.requestData.toDto(),
        )
        val responseDocuments = request.responseData.map { (statusCode, response) ->
            SaaSMongoHttpResponseDto(
                id = ObjectId(),
                requestId = requestId,
                metadata = metadata,
                statusCode = statusCode,
                description = response.description,
                headers = response.headers.map { it.toDto() },
                body = response.body?.toDto(),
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

    private companion object {
        const val SERVER_NODE = "server"
        const val HTTP_REQUEST_NODE = "http_request"
        const val RESPONSE_NODE = "http_response"
        const val MOCK_NODE = "mock"
        const val INITIAL_VERSION = 1L
    }
}
