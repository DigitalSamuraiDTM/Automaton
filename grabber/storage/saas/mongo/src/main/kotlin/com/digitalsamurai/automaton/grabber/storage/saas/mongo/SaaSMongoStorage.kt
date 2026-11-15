package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApiDiff
import com.digitalsamurai.automaton.grabber.representation.HttpRequestType
import com.digitalsamurai.automaton.grabber.representation.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.ResponseData
import com.digitalsamurai.automaton.grabber.representation.compare
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberSyncApiResult
import com.mongodb.MongoWriteException
import com.mongodb.client.ClientSession
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoCollection
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Updates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.bson.Document
import org.bson.types.ObjectId
import java.time.Instant
import java.util.*

internal class SaaSMongoStorage(
    private val client: MongoClient,
    private val collection: MongoCollection<Document>,
) : AutomatonGrabberStorage<SaaSMongoStorageMeta>, AutoCloseable {

    private val json = Json {
        classDiscriminator = "_kind"
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    init {
        createBusinessKeyIndexes()
    }

    /**
     * Creates unique indexes for the business keys of all node types.
     *
     * @return Unit after MongoDB creates or confirms the indexes.
     */
    private fun createBusinessKeyIndexes() {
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
    }

    /**
     * Creates a unique index only for documents of the specified node type.
     *
     * @param nodeType node type covered by the partial index.
     * @param fields ordered business-key fields.
     * @param indexName MongoDB index name.
     * @return Unit after MongoDB creates or confirms the index.
     */
    private fun createUniqueBusinessKeyIndex(
        nodeType: String,
        fields: List<String>,
        indexName: String,
    ) {
        collection.createIndex(
            Indexes.ascending(fields),
            IndexOptions()
                .name(indexName)
                .unique(true)
                .partialFilterExpression(Filters.eq("nodeType", nodeType))
        )
    }

    /**
     * Reads and reconstructs all server trees owned by the team.
     * The API info is empty because MongoDB has no API root document.
     *
     * @param meta MongoDB storage metadata containing the team identifier.
     * @return API representation containing all stored server trees.
     */
    override suspend fun getApi(meta: SaaSMongoStorageMeta): AutomatonGrabberParsedApi {
        val documents = withContext(Dispatchers.IO) {
            collection.find(Filters.eq("metadata.teamId", meta.teamId)).toList()
        }
        return toParsedApi(documents)
    }

    /**
     * Reconstructs domain trees from a consistent storage snapshot.
     *
     * @param documents server, request and response documents to reconstruct.
     * @return API representation without storage identifiers and metadata.
     */
    private fun toParsedApi(documents: List<Document>): AutomatonGrabberParsedApi {
        val servers = documents
            .filter { it.getString("nodeType") == SERVER_NODE }
            .sortedBy { it.getString("url") }
            .map { serverDocument ->
                val serverId = serverDocument.getObjectId("_id")
                val requests = documents
                    .filter {
                        it.getString("nodeType") == HTTP_REQUEST_NODE &&
                            it.getObjectId("serverId") == serverId
                    }
                    .sortedBy { it.getString("path") }
                    .map { requestDocument ->
                        val responseData = Document()
                        documents
                            .filter {
                                it.getString("nodeType") == RESPONSE_NODE &&
                                    it.getObjectId("requestId") == requestDocument.getObjectId("_id")
                            }
                            .sortedBy { it.getInteger("statusCode") }
                            .forEach { responseDocument ->
                                responseData[responseDocument.getInteger("statusCode").toString()] = responseDocument
                            }
                        val requestWithResponses = Document(requestDocument)
                            .append("responseData", responseData)
                        json.decodeFromString(
                            ParsedApiRequest.Http.serializer(),
                            requestWithResponses.toJson(),
                        )
                    }
                AutomatonGrabberParsedApi.Server(
                    name = serverDocument.getString("name"),
                    url = serverDocument.getString("url"),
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
     * @return domain diff after applying it, or a conflict after a complete transaction rollback.
     */
    override suspend fun syncApi(
        request: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberSyncApiResult {
        val currentDocuments = withContext(Dispatchers.IO) {
            collection.find(Filters.eq("metadata.teamId", meta.teamId)).toList()
        }
        val managedDocuments = currentDocuments.filter { isSyncNode(it) && isManaged(it, meta) }
        val diff = toParsedApi(managedDocuments) compare request
        val operations = createWriteOperations(diff, request, managedDocuments, meta)
        if (operations.isEmpty()) {
            return AutomatonGrabberSyncApiResult.Applied(diff)
        }
        return try {
            client.startSession().use { session ->
                withContext(Dispatchers.IO) {
                    session.withTransaction {
                        applySyncOperations(session, operations, meta)
                    }
                }
            }
            AutomatonGrabberSyncApiResult.Applied(diff)
        } catch (exception: SaaSMongoSyncConflictException) {
            AutomatonGrabberSyncApiResult.Conflict(
                node = exception.node,
                expectedVersion = exception.expectedVersion,
                reason = exception.message,
            )
        }
    }

    /**
     * Applies insert, CAS update and CAS delete operations inside the current transaction.
     *
     * @param session session owning the transaction.
     * @param operations operations produced from the desired and current trees.
     * @param meta operation execution metadata.
     * @return Unit after every operation succeeds.
     */
    private fun applySyncOperations(
        session: ClientSession,
        operations: List<SaaSMongoSyncOperation>,
        meta: SaaSMongoStorageMeta,
    ) {
        val timestamp = Date.from(Instant.now())
        operations.forEach { operation ->
            try {
                when (operation) {
                    is SaaSMongoSyncOperation.Insert -> collection.insertOne(session, operation.document)
                    is SaaSMongoSyncOperation.Update -> {
                        val updates = mutableListOf(
                            Updates.inc("metadata.version", 1),
                            Updates.set("metadata.updatedBy", createActorDocument(meta.actor)),
                            Updates.set("metadata.updatedAt", timestamp),
                            Updates.set("metadata.sourceRevision", meta.sourceRevision),
                        )
                        operation.content.forEach { (field, value) -> updates += Updates.set(field, value) }
                        val result = collection.updateOne(
                            session,
                            Filters.and(
                                Filters.eq("_id", operation.id),
                                Filters.eq("metadata.version", operation.expectedVersion),
                            ),
                            Updates.combine(updates),
                        )
                        if (result.matchedCount == 0L) {
                            throw SaaSMongoSyncConflictException(
                                node = operation.node,
                                expectedVersion = operation.expectedVersion,
                                message = "Node was changed or deleted concurrently",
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
                            throw SaaSMongoSyncConflictException(
                                node = operation.node,
                                expectedVersion = operation.expectedVersion,
                                message = "Node was changed or deleted concurrently",
                            )
                        }
                    }
                }
            } catch (exception: MongoWriteException) {
                throw SaaSMongoSyncConflictException(
                    node = operation.node,
                    expectedVersion = operation.expectedVersion,
                    message = exception.message,
                )
            }
        }
    }

    /**
     * Translates a domain diff into storage writes without comparing BSON documents.
     *
     * @param diff changes between the current and desired domain trees.
     * @param desiredApi desired API state used as the source of inserted and updated content.
     * @param currentDocuments current managed storage snapshot.
     * @param meta operation execution metadata.
     * @return insert, CAS update and CAS delete operations.
     */
    private fun createWriteOperations(
        diff: AutomatonGrabberParsedApiDiff,
        desiredApi: AutomatonGrabberParsedApi,
        currentDocuments: List<Document>,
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
                            val tree = createTreeDocuments(
                                AutomatonGrabberParsedApi(
                                    info = AutomatonGrabberParsedApi.Info(name = "", description = null),
                                    servers = listOf(server),
                                ),
                                meta,
                            ).single()
                            tree.documents.forEach { document ->
                                operations += SaaSMongoSyncOperation.Insert(
                                    node = createNodeKey(document, tree.documents),
                                    document = document,
                                )
                            }
                        }
                        AutomatonGrabberNodeChange.Type.UPDATED -> {
                            val server = desiredApi.servers.first { it.url == node.url }
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                id = current!!.getObjectId("_id"),
                                expectedVersion = getVersion(current),
                                content = Document("nodeType", SERVER_NODE)
                                    .append("name", server.name)
                                    .append("url", server.url)
                                    .let(::createContentDocument),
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
                            val documents = createHttpRequestDocuments(
                                request = request,
                                serverId = currentServer.getObjectId("_id"),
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
                            val content = Document.parse(json.encodeToString(ParsedApiRequest.Http.serializer(), request))
                                .append("nodeType", HTTP_REQUEST_NODE)
                                .let(::createContentDocument)
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                id = current!!.getObjectId("_id"),
                                expectedVersion = getVersion(current),
                                content = content,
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
                            val document = Document.parse(json.encodeToString(ResponseData.serializer(), response))
                                .append("_id", ObjectId())
                                .append("nodeType", RESPONSE_NODE)
                                .append("requestId", currentRequest.getObjectId("_id"))
                                .append("statusCode", node.statusCode)
                                .append("metadata", createMetadataDocument(metadata))
                            operations += SaaSMongoSyncOperation.Insert(node = node, document = document)
                        }
                        AutomatonGrabberNodeChange.Type.UPDATED -> {
                            val response = desiredApi.findRequest(requestKey).responseData.getValue(node.statusCode)
                            val content = Document.parse(json.encodeToString(ResponseData.serializer(), response))
                                .append("nodeType", RESPONSE_NODE)
                                .let(::createContentDocument)
                            operations += SaaSMongoSyncOperation.Update(
                                node = node,
                                id = current!!.getObjectId("_id"),
                                expectedVersion = getVersion(current),
                                content = content,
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
            currentServers = currentDocuments.filter { it.getString("nodeType") == SERVER_NODE },
            currentRequests = currentDocuments.filter { it.getString("nodeType") == HTTP_REQUEST_NODE },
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
     * Creates a CAS delete for an existing document.
     *
     * @param node domain business key.
     * @return delete operation pinned to the snapshot version.
     */
    private fun Document.toDelete(node: AutomatonGrabberNodeKey): SaaSMongoSyncOperation.Delete {
        return SaaSMongoSyncOperation.Delete(
            node = node,
            id = getObjectId("_id"),
            expectedVersion = getVersion(this),
        )
    }

    /**
     * Extracts API content without storage identifiers and metadata.
     *
     * @param document stored or desired node document.
     * @return document containing only synchronizable API fields.
     */
    private fun createContentDocument(document: Document): Document {
        val fields = when (document.getString("nodeType")) {
            SERVER_NODE -> listOf("name", "url")
            HTTP_REQUEST_NODE -> listOf("path", "pathParameters", "type", "description", "requestData")
            RESPONSE_NODE -> listOf("description", "headers", "body")
            else -> throw IllegalArgumentException("Unsupported node type")
        }
        return Document().apply {
            fields.forEach { field -> append(field, document[field]) }
        }
    }

    /**
     * Adds CAS writes for parents whose direct children are inserted or removed.
     *
     * @param operations mutable synchronization plan.
     * @param currentDocuments current team documents.
     * @param currentServers current managed servers.
     * @param currentRequests current managed requests.
     * @return Unit after structural guards are merged into the plan.
     */
    private fun addStructuralGuards(
        operations: MutableList<SaaSMongoSyncOperation>,
        currentDocuments: List<Document>,
        currentServers: List<Document>,
        currentRequests: List<Document>,
    ) {
        val serverIds = currentServers.map { it.getObjectId("_id") }.toSet()
        val requestIds = currentRequests.map { it.getObjectId("_id") }.toSet()
        val changedServerIds = operations.mapNotNull { operation ->
            if (operation.node !is AutomatonGrabberNodeKey.HttpRequest ||
                operation.changeType == AutomatonGrabberNodeChange.Type.UPDATED
            ) {
                return@mapNotNull null
            }
            when (operation) {
                is SaaSMongoSyncOperation.Insert -> operation.document.getObjectId("serverId")
                is SaaSMongoSyncOperation.Delete -> currentDocuments
                    .first { it.getObjectId("_id") == operation.id }
                    .getObjectId("serverId")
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
                is SaaSMongoSyncOperation.Insert -> operation.document.getObjectId("requestId")
                is SaaSMongoSyncOperation.Delete -> currentDocuments
                    .first { it.getObjectId("_id") == operation.id }
                    .getObjectId("requestId")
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
     * @param currentDocuments current team documents.
     * @param id parent document identifier.
     * @param changedField structural field represented by this guard.
     * @return Unit after the parent CAS operation is added or extended.
     */
    private fun addStructuralGuard(
        operations: MutableList<SaaSMongoSyncOperation>,
        currentDocuments: List<Document>,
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
        val current = currentDocuments.first { it.getObjectId("_id") == id }
        operations += SaaSMongoSyncOperation.Update(
            node = createNodeKey(current, currentDocuments),
            id = id,
            expectedVersion = getVersion(current),
            content = createContentDocument(current),
            changedFields = setOf(changedField),
        )
    }

    /**
     * Creates a public business key for a stored or desired node.
     *
     * @param document node document.
     * @param documents tree used to resolve parent identifiers.
     * @return business key of the node.
     */
    private fun createNodeKey(document: Document, documents: List<Document>): AutomatonGrabberNodeKey {
        return when (document.getString("nodeType")) {
            SERVER_NODE -> AutomatonGrabberNodeKey.Server(url = document.getString("url"))
            HTTP_REQUEST_NODE -> {
                val server = documents.first { it.getObjectId("_id") == document.getObjectId("serverId") }
                AutomatonGrabberNodeKey.HttpRequest(
                    serverUrl = server.getString("url"),
                    type = HttpRequestType.valueOf(document.getString("type")),
                    path = document.getString("path"),
                )
            }
            RESPONSE_NODE -> {
                val request = documents.first { it.getObjectId("_id") == document.getObjectId("requestId") }
                val server = documents.first { it.getObjectId("_id") == request.getObjectId("serverId") }
                AutomatonGrabberNodeKey.Response(
                    serverUrl = server.getString("url"),
                    requestType = HttpRequestType.valueOf(request.getString("type")),
                    path = request.getString("path"),
                    statusCode = document.getInteger("statusCode"),
                )
            }
            else -> throw IllegalArgumentException("Unsupported node type")
        }
    }

    /**
     * Checks whether the actor owns management of the document.
     *
     * @param document stored node document.
     * @param meta operation execution metadata.
     * @return true when synchronization may change this document.
     */
    private fun isManaged(document: Document, meta: SaaSMongoStorageMeta): Boolean {
        val metadata = document["metadata"] as Document
        val management = metadata["management"] as Document
        return when (val actor = meta.actor) {
            is SaaSActorMeta.User -> management.getString("type") == "manual"
            is SaaSActorMeta.Integration -> management.getString("type") == "integration" &&
                management.getString("integrationId") == actor.id
        }
    }

    /**
     * Reads the optimistic concurrency version from a node.
     *
     * @param document stored node document.
     * @return current metadata version.
     */
    private fun getVersion(document: Document): Long {
        return (document["metadata"] as Document).getLong("version")
    }

    /**
     * Checks whether a document belongs to the synchronized server tree model.
     *
     * @param document stored document.
     * @return true for server, HTTP request and HTTP response nodes.
     */
    private fun isSyncNode(document: Document): Boolean {
        return document.getString("nodeType") in setOf(SERVER_NODE, HTTP_REQUEST_NODE, RESPONSE_NODE)
    }

    /**
     * Creates initial metadata shared by all nodes of the new tree.
     *
     * @param meta operation execution metadata.
     * @return metadata for newly created nodes.
     */
    private fun createNodeMetadata(meta: SaaSMongoStorageMeta): SaaSMongoNodeMetadata {
        val timestamp = Instant.now()
        return SaaSMongoNodeMetadata(
            teamId = meta.teamId,
            management = when (val actor = meta.actor) {
                is SaaSActorMeta.User -> SaaSManagementMeta.Manual
                is SaaSActorMeta.Integration -> SaaSManagementMeta.Integration(actor.id)
            },
            createdBy = meta.actor,
            createdAt = timestamp,
            updatedBy = meta.actor,
            updatedAt = timestamp,
            version = INITIAL_VERSION,
            sourceRevision = meta.sourceRevision,
        )
    }

    /**
     * Converts node metadata into a MongoDB document.
     *
     * @param metadata node metadata.
     * @return BSON-compatible metadata document.
     */
    private fun createMetadataDocument(metadata: SaaSMongoNodeMetadata): Document {
        return Document("teamId", metadata.teamId)
            .append(
                "management",
                when (val management = metadata.management) {
                    SaaSManagementMeta.Manual -> Document("type", "manual")
                    is SaaSManagementMeta.Integration -> Document("type", "integration")
                        .append("integrationId", management.integrationId)
                }
            )
            .append("createdBy", createActorDocument(metadata.createdBy))
            .append("createdAt", Date.from(metadata.createdAt))
            .append("updatedBy", createActorDocument(metadata.updatedBy))
            .append("updatedAt", Date.from(metadata.updatedAt))
            .append("version", metadata.version)
            .append("sourceRevision", metadata.sourceRevision)
    }

    /**
     * Converts an actor into a MongoDB document.
     *
     * @param actor operation actor.
     * @return document with actor type and identifier.
     */
    private fun createActorDocument(actor: SaaSActorMeta): Document {
        return when (actor) {
            is SaaSActorMeta.User -> Document("type", "user").append("id", actor.id)
            is SaaSActorMeta.Integration -> Document("type", "integration").append("id", actor.id)
        }
    }

    /**
     * Creates independent server documents and all their descendant nodes.
     *
     * @param request parsed API specification.
     * @param meta operation execution metadata.
     * @return server trees with documents linked by parent identifiers.
     */
    private fun createTreeDocuments(
        request: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta,
    ): List<TreeDocuments> {
        val metadata = createNodeMetadata(meta)
        return request.servers.map { server ->
            val serverId = ObjectId()
            val documents = mutableListOf<Document>()
            documents += Document("_id", serverId)
                .append("nodeType", SERVER_NODE)
                .append("metadata", createMetadataDocument(metadata))
                .append("name", server.name)
                .append("url", server.url)
            server.requests.forEach { parsedRequest ->
                when (parsedRequest) {
                    is ParsedApiRequest.Http -> documents += createHttpRequestDocuments(
                        request = parsedRequest,
                        serverId = serverId,
                        metadata = metadata,
                    )
                }
            }
            TreeDocuments(url = server.url, documents = documents)
        }
    }

    private data class TreeDocuments(
        val url: String,
        val documents: List<Document>,
    )

    /**
     * Creates an HTTP request node and its response child nodes.
     *
     * @param request HTTP request representation.
     * @param serverId identifier of the parent server document.
     * @param metadata metadata assigned to the new nodes.
     * @return request document followed by response documents.
     */
    private fun createHttpRequestDocuments(
        request: ParsedApiRequest.Http,
        serverId: ObjectId,
        metadata: SaaSMongoNodeMetadata,
    ): List<Document> {
        val requestId = ObjectId()
        val requestDocument = Document.parse(
            json.encodeToString(ParsedApiRequest.Http.serializer(), request)
        )
            .append("_id", requestId)
            .append("nodeType", HTTP_REQUEST_NODE)
            .append("serverId", serverId)
            .append("metadata", createMetadataDocument(metadata))
        requestDocument.remove("responseData")
        val responseDocuments = request.responseData.map { (statusCode, response) ->
            Document.parse(json.encodeToString(ResponseData.serializer(), response))
                .append("_id", ObjectId())
                .append("nodeType", RESPONSE_NODE)
                .append("requestId", requestId)
                .append("statusCode", statusCode)
                .append("metadata", createMetadataDocument(metadata))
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
        const val INITIAL_VERSION = 1L
    }
}
