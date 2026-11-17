package com.digitalsamurai.automaton.grabber.storage.saas.mongo.models

import com.digitalsamurai.automaton.grabber.representation.mocks.AutomatonGrabberMock
import com.digitalsamurai.automaton.grabber.representation.mocks.MockResponseData
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.bson.types.ObjectId

@Serializable
internal data class SaaSMongoMockDto(
    @SerialName("_id")
    @Contextual
    override val id: ObjectId,
    override val metadata: SaaSMongoNodeMetadataDto,
    val mockId: String,
    val name: String,
    val description: String?,
    @Contextual
    val responseId: ObjectId,
    val headers: Map<String, String>,
    val body: SaaSMongoMockResponseBodyDto?,
    val status: SaaSMongoMockStatusDto,
) : SaaSMongoNodeDto {
    override val nodeType: String = "mock"
}

/**
 * Converts a stored mock into its domain representation.
 *
 * @return domain mock with its persisted statuses.
 */
internal fun SaaSMongoMockDto.toDomain(): AutomatonGrabberMock {
    return AutomatonGrabberMock(
        id = mockId,
        name = name,
        description = description,
        responseData = MockResponseData(
            headers = headers,
            body = body?.toDomain(),
        ),
        responseId = responseId.toHexString(),
        version = metadata.version,
        status = status.toDomain(),
    )
}
