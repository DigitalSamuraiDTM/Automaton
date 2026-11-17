package com.digitalsamurai.automaton.grabber.storage.saas.mongo.ext

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberException
import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.validateAgainst
import com.digitalsamurai.automaton.grabber.representation.parsedapi.ResponseData
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorage.Companion.MOCK_NODE
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorage.Companion.RESPONSE_NODE
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoHttpResponseDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoMockDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeMetadataDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDomain
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.toDto
import com.mongodb.client.model.Filters
import com.mongodb.kotlin.client.coroutine.ClientSession
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.flow.toList
import org.bson.types.ObjectId

internal interface SaaSMongoStorageExt {

    /**
     * Parses the response ObjectId of a mock.
     *
     * @param mock mock containing the public response identifier.
     * @return parsed ObjectId.
     * @throws AutomatonGrabberException.ResponseNotFound when the identifier is invalid.
     */
    fun objectId(mock: AutomatonGrabberMock): ObjectId {
        return try {
            ObjectId(mock.responseId)
        } catch (exception: IllegalArgumentException) {
            throw AutomatonGrabberException.ResponseNotFound(
                mockId = mock.id,
                responseId = mock.responseId,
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
     * Finds a mock by its public identifier and parent response.
     *
     * @param teamId team identifier.
     * @param responseId parent response identifier.
     * @param mockId public mock identifier.
     * @return stored mock DTO.
     * @throws AutomatonGrabberException.MockNotFound when the mock is absent.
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
            ?: throw AutomatonGrabberException.MockNotFound(mockId, responseId.toHexString())
    }

    /**
     * Finds a response by its identifier in the team scope.
     *
     * @param responseId response identifier.
     * @param teamId team identifier.
     * @param mockId identifier of the mock requesting the response.
     * @return stored response DTO.
     * @throws AutomatonGrabberException.ResponseNotFound when the response is absent.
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
            ?: throw AutomatonGrabberException.ResponseNotFound(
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
     * Validates mock response data against the current response schema.
     *
     * @param responseData current response schema.
     * @return Unit when the mock is valid.
     * @throws AutomatonGrabberException.InvalidResponse when validation fails.
     */
    fun AutomatonGrabberMock.ensureValidResponse(responseData: ResponseData) {
        val validationErrors = validateAgainst(responseData)
        if (validationErrors.isNotEmpty()) {
            throw AutomatonGrabberException.InvalidResponse(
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
     * Replaces a document only when its snapshot version still matches.
     *
     * @param session optional session owning the transaction.
     * @param id document identifier.
     * @param expectedVersion version read in the operation snapshot.
     * @param document replacement DTO.
     * @param onConflict handler for a missing version match.
     * @return Unit after a successful replacement.
     */
    suspend fun MongoCollection<SaaSMongoNodeDto>.replaceByVersion(
        session: ClientSession? = null,
        id: ObjectId,
        expectedVersion: Long,
        document: SaaSMongoNodeDto,
        onConflict: () -> Unit,
    ) {
        val filter = Filters.and(
            Filters.eq("_id", id),
            Filters.eq("metadata.version", expectedVersion),
        )
        val result = if (session == null) {
            replaceOne(filter, document)
        } else {
            replaceOne(session, filter, document)
        }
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
