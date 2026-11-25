package com.digitalsamurai.automaton.grabber.storage.saas.mongo.ext

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.exception.common.InvalidResponse
import com.digitalsamurai.automaton.grabber.representation.exception.common.MockNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ResponseNotFound
import com.digitalsamurai.automaton.grabber.representation.exception.common.ServerNotFound
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.validateAgainst
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ParsedApiRequest
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorage.Companion.MOCK_NODE
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorage.Companion.RESPONSE_NODE
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorage.Companion.SERVER_NODE
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoHttpRequestDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoHttpResponseDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoMockDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeMetadataDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoServerDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDomain
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDto
import com.mongodb.MongoWriteException
import com.mongodb.client.model.Filters
import com.mongodb.kotlin.client.coroutine.ClientSession
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.flow.toList
import org.bson.types.ObjectId

internal interface SaaSMongoStorageExt {

    /**
     * Executes an operation and throws the mapped error when it fails.
     *
     * @param errorMapper transformation for an operation failure.
     * @param block operation to execute.
     * @return value produced by the operation.
     */
    suspend fun <T> mapStorageErrors(
        errorMapper: (Throwable) -> AutomatonGrabberException,
        block: suspend () -> T,
    ): T {
        return try {
            block()
        } catch (exception: java.util.concurrent.CancellationException) {
            throw exception
        } catch (exception: Throwable) {
            throw errorMapper(exception)
        }
    }

    /**
     * Parses the public response identifier of a mock operation.
     *
     * @param responseId source hexadecimal response identifier.
     * @param mockId identifier of the mock requesting the response.
     * @return parsed ObjectId.
     * @throws ResponseNotFound when the identifier is invalid.
     */
    fun objectId(responseId: String, mockId: String): ObjectId {
        return try {
            ObjectId(responseId)
        } catch (_: IllegalArgumentException) {
            throw ResponseNotFound(
                mockId = mockId,
                responseId = responseId,
                details = listOf("Response identifier is invalid"),
            )
        }
    }

    /**
     * Reads all documents in the team scope.
     *
     * @param teamId team identifier.
     * @return team documents.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.documents(teamId: String): List<SaaSMongoNodeDto> {
        return find(Filters.eq("metadata.teamId", teamId)).toList()
    }

    /**
     * Finds all server documents with the specified business key.
     *
     * @param url server URL business key.
     * @return non-empty list of matching servers across teams.
     * @throws ServerNotFound when no server has the requested URL.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.servers(url: String): List<SaaSMongoServerDto> {
        val documents = find(
            Filters.and(
                Filters.eq("nodeType", SERVER_NODE),
                Filters.eq("url", url),
            ),
        ).toList().filterIsInstance<SaaSMongoServerDto>()
        if (documents.isEmpty()) {
            throw ServerNotFound(url)
        }
        return documents
    }

    /**
     * Finds a mock by its public identifier and parent response.
     *
     * @param teamId team identifier.
     * @param responseId parent response identifier.
     * @param mockId public mock identifier.
     * @return stored mock DTO.
     * @throws MockNotFound when the mock is absent.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.mock(
        teamId: String,
        responseId: ObjectId,
        mockId: String,
    ): SaaSMongoMockDto {
        return find(
            Filters.and(
                Filters.eq("metadata.teamId", teamId),
                Filters.eq("nodeType", MOCK_NODE),
                Filters.eq("mockId", mockId),
                Filters.eq("responseId", responseId),
            ),
        ).toList().firstOrNull() as? SaaSMongoMockDto
            ?: throw MockNotFound(mockId, responseId.toHexString())
    }

    /**
     * Finds a response by its identifier in the team scope.
     *
     * @param responseId response identifier.
     * @param teamId team identifier.
     * @param mockId identifier of the mock requesting the response.
     * @return stored response DTO.
     * @throws ResponseNotFound when the response is absent.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.response(
        responseId: ObjectId,
        teamId: String,
        mockId: String,
    ): SaaSMongoHttpResponseDto {
        return find(
            Filters.and(
                Filters.eq("_id", responseId),
                Filters.eq("metadata.teamId", teamId),
                Filters.eq("nodeType", RESPONSE_NODE),
            ),
        ).toList().firstOrNull() as? SaaSMongoHttpResponseDto
            ?: throw ResponseNotFound(
                mockId = mockId,
                responseId = responseId.toHexString(),
                details = listOf("Response is not present in the current API"),
            )
    }

    /**
     * Converts a response DTO into domain response data.
     *
     * @return domain response data with the persisted identifier.
     */
    fun SaaSMongoHttpResponseDto.toResponseData(): ResponseData {
        return ResponseData(
            description = description,
            headers = headers.map { it.toDomain() },
            body = body?.toDomain(),
            id = id.toHexString(),
        )
    }

    /**
     * Converts a request DTO and its responses into the domain representation.
     *
     * @param responses persisted child response DTOs.
     * @return domain HTTP request with public response identifiers.
     */
    fun SaaSMongoHttpRequestDto.toDomain(
        responses: List<SaaSMongoHttpResponseDto>,
    ): ParsedApiRequest.Http {
        val responseData = responses.sortedBy { it.statusCode }
            .associate { response -> response.statusCode to response.toResponseData() }
        return ParsedApiRequest.Http(
            path = path,
            pathParameters = pathParameters.toDomain(),
            type = type.toDomain(),
            description = description,
            requestData = requestData.toDomain(),
            responseData = responseData,
            status = status.toDomain(),
        )
    }

    /**
     * Validates mock response data against the current response schema.
     *
     * @param responseData current response schema.
     * @return Unit when the mock is valid.
     * @throws InvalidResponse when validation fails.
     */
    fun AutomatonGrabberMock.ensureValidResponse(responseData: ResponseData) {
        val validationErrors = validateAgainst(responseData)
        if (validationErrors.isNotEmpty()) {
            throw InvalidResponse(
                mockId = id,
                responseId = responseId,
                details = validationErrors,
            )
        }
    }

    /**
     * Executes a block in a transaction and commits or aborts it.
     *
     * @param block transactional operations.
     * @return Unit after the transaction finishes.
     */
    suspend fun MongoClient.withTransaction(block: suspend (ClientSession) -> Unit) {
        startSession().use { session ->
            session.startTransaction()
            try {
                block(session)
                session.commitTransaction()
            } catch (exception: Throwable) {
                session.abortTransaction()
                throw exception
            }
        }
    }

    /**
     * Inserts a document or delegates a MongoDB write error to the supplied handler.
     *
     * @param session session owning the transaction.
     * @param document document to insert.
     * @param throwable handler that maps or throws a typed operation error.
     * @return Unit after insertion succeeds or the handler finishes.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.insertOneOr(
        session: ClientSession,
        document: SaaSMongoNodeDto,
        throwable: (MongoWriteException) -> Unit,
    ) {
        try {
            insertOne(session, document)
        } catch (exception: MongoWriteException) {
            throwable(exception)
        }
    }

    /**
     * Replaces a document only when its snapshot version still matches.
     *
     * @param session session owning the transaction.
     * @param id document identifier.
     * @param expectedVersion version read in the operation snapshot.
     * @param document replacement DTO.
     * @param onConflict handler for a missing version match.
     * @return Unit after a successful replacement.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.replaceByVersion(
        session: ClientSession,
        id: ObjectId,
        expectedVersion: Long,
        document: SaaSMongoNodeDto,
        onConflict: () -> Unit,
    ) {
        val result = replaceOne(
            session,
            Filters.and(
                Filters.eq("_id", id),
                Filters.eq("metadata.version", expectedVersion),
            ),
            document,
        )
        if (result.matchedCount == 0L) {
            onConflict()
        }
    }

    /**
     * Deletes a document only when its snapshot version still matches.
     *
     * @param session session owning the transaction.
     * @param id document identifier.
     * @param expectedVersion version read in the operation snapshot.
     * @param onConflict handler for a missing version match.
     * @return Unit after a successful deletion.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.deleteByVersion(
        session: ClientSession,
        id: ObjectId,
        expectedVersion: Long,
        onConflict: () -> Unit,
    ) {
        val result = deleteOne(
            session,
            Filters.and(
                Filters.eq("_id", id),
                Filters.eq("metadata.version", expectedVersion),
            ),
        )
        if (result.deletedCount == 0L) {
            onConflict()
        }
    }

    /**
     * Creates a response DTO from domain response data.
     *
     * @param id response document identifier.
     * @param requestId parent request identifier.
     * @param metadata persistence metadata.
     * @param statusCode HTTP status code.
     * @param response domain response data.
     * @return response DTO.
     */
    fun createResponseDto(
        id: ObjectId,
        requestId: ObjectId,
        metadata: SaaSMongoNodeMetadataDto,
        statusCode: Int,
        response: ResponseData,
    ): SaaSMongoHttpResponseDto {
        return SaaSMongoHttpResponseDto(
            id = id,
            requestId = requestId,
            metadata = metadata,
            statusCode = statusCode,
            description = response.description,
            headers = response.headers.map { it.toDto() },
            body = response.body?.toDto(),
        )
    }
}
