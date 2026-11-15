package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.bson.BsonDateTime
import org.bson.codecs.kotlinx.BsonDecoder
import org.bson.codecs.kotlinx.BsonEncoder
import java.time.Instant

@Serializable
internal data class SaaSMongoNodeMetadataDto(
    val teamId: String,
    val management: SaaSManagementMetaDto,
    val createdBy: SaaSActorDto,
    @Serializable(with = InstantAsBsonDateTimeSerializer::class)
    val createdAt: Instant,
    val updatedBy: SaaSActorDto,
    @Serializable(with = InstantAsBsonDateTimeSerializer::class)
    val updatedAt: Instant,
    val version: Long,
    val sourceRevision: String?,
)

@Serializable
internal sealed interface SaaSManagementMetaDto {

    @Serializable
    data object ManualDto : SaaSManagementMetaDto

    @Serializable
    data class IntegrationDto(
        val integrationId: String,
    ) : SaaSManagementMetaDto
}

@Serializable
internal sealed interface SaaSActorDto {

    val id: String

    @Serializable
    data class UserDto(
        override val id: String,
    ) : SaaSActorDto

    @Serializable
    data class IntegrationDto(
        override val id: String,
    ) : SaaSActorDto
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
internal object InstantAsBsonDateTimeSerializer : KSerializer<Instant> {

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
        "InstantAsBsonDateTime",
        PrimitiveKind.LONG,
    )

    /**
     * Encodes an instant as a BSON date-time value.
     *
     * @param encoder BSON encoder.
     * @param value instant to encode.
     * @return Unit after encoding the value.
     */
    override fun serialize(encoder: Encoder, value: Instant) {
        when (encoder) {
            is BsonEncoder -> encoder.encodeBsonValue(BsonDateTime(value.toEpochMilli()))
            else -> throw SerializationException("Instant is not supported by ${encoder::class}")
        }
    }

    /**
     * Decodes a BSON date-time value into an instant.
     *
     * @param decoder BSON decoder.
     * @return decoded instant.
     */
    override fun deserialize(decoder: Decoder): Instant {
        return when (decoder) {
            is BsonDecoder -> Instant.ofEpochMilli(decoder.decodeBsonValue().asDateTime().value)
            else -> throw SerializationException("Instant is not supported by ${decoder::class}")
        }
    }
}
