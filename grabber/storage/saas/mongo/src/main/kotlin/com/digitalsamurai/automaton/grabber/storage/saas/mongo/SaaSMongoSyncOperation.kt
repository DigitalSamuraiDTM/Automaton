package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.AutomatonGrabberNodeKey
import org.bson.types.ObjectId

internal sealed interface SaaSMongoSyncOperation {

    val node: AutomatonGrabberNodeKey
    val changeType: AutomatonGrabberNodeChange.Type
    val changedFields: Set<String>
    val expectedVersion: Long?

    data class Insert(
        override val node: AutomatonGrabberNodeKey,
        val document: SaaSMongoNodeDto,
    ) : SaaSMongoSyncOperation {
        override val changeType = AutomatonGrabberNodeChange.Type.ADDED
        override val changedFields = emptySet<String>()
        override val expectedVersion = null
    }

    data class Update(
        override val node: AutomatonGrabberNodeKey,
        val document: SaaSMongoNodeDto,
        override val changedFields: Set<String>,
    ) : SaaSMongoSyncOperation {
        val id: ObjectId = document.id
        override val expectedVersion: Long = document.metadata.version
        override val changeType = AutomatonGrabberNodeChange.Type.UPDATED
    }

    data class Delete(
        override val node: AutomatonGrabberNodeKey,
        val id: ObjectId,
        override val expectedVersion: Long,
    ) : SaaSMongoSyncOperation {
        override val changeType = AutomatonGrabberNodeChange.Type.REMOVED
        override val changedFields = emptySet<String>()
    }
}

internal class SaaSMongoSyncConflictException(
    val node: AutomatonGrabberNodeKey,
    val expectedVersion: Long?,
    override val message: String?,
) : RuntimeException(message)
