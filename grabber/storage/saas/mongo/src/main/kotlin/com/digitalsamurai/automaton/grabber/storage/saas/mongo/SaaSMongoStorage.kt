package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberParsedApi
import com.digitalsamurai.automaton.grabber.representation.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.ResponseData
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberInsertResult
import com.digitalsamurai.automaton.grabber.storage.api.AutomatonGrabberStorage
import com.mongodb.MongoBulkWriteException
import com.mongodb.client.ClientSession
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoCollection
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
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
     * Atomically inserts all server trees in one MongoDB transaction.
     *
     * @param request parsed API specification.
     * @param meta MongoDB storage metadata.
     * @return insertion result where either every server is inserted or no server is inserted.
     */
    override suspend fun insertApi(
        request: AutomatonGrabberParsedApi,
        meta: SaaSMongoStorageMeta,
    ): AutomatonGrabberInsertResult {
        val trees = createTreeDocuments(request, meta)
        if (trees.isEmpty()) {
            return AutomatonGrabberInsertResult(servers = emptyList())
        }
        return try {
            client.startSession().use { session ->
                withContext(Dispatchers.IO) {
                    session.withTransaction {
                        trees.forEach { tree -> insertTree(session, tree) }
                    }
                }
            }
            AutomatonGrabberInsertResult(
                servers = trees.map { tree ->
                    AutomatonGrabberInsertResult.Server(
                        url = tree.url,
                        status = AutomatonGrabberInsertResult.Status.INSERTED,
                        insertedNodeCount = tree.documents.size,
                        totalNodeCount = tree.documents.size,
                        error = null,
                    )
                },
            )
        } catch (exception: MongoBulkWriteException) {
            AutomatonGrabberInsertResult(
                servers = trees.map { tree ->
                    AutomatonGrabberInsertResult.Server(
                        url = tree.url,
                        status = AutomatonGrabberInsertResult.Status.NOT_INSERTED,
                        insertedNodeCount = 0,
                        totalNodeCount = tree.documents.size,
                        error = exception.message,
                    )
                },
            )
        }
    }

    /**
     * Inserts one server tree using the transaction shared by the whole API import.
     *
     * @param session session owning the current transaction.
     * @param tree server URL and its documents.
     * @return Unit after MongoDB accepts the insert command.
     */
    private fun insertTree(session: ClientSession, tree: TreeDocuments) {
        collection.insertMany(session, tree.documents)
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
