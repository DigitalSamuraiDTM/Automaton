package com.digitalsamurai.automaton.grabber.storage.saas.mongo

import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeChange
import com.digitalsamurai.automaton.grabber.representation.parsedapi.AutomatonGrabberNodeKey
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoMockDto
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.models.SaaSMongoNodeDto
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

    data class UpdateMocks(
        override val node: AutomatonGrabberNodeKey.HttpRequest,
        val documents: List<SaaSMongoMockDto>,
    ) : SaaSMongoSyncOperation {
        override val changeType = AutomatonGrabberNodeChange.Type.UPDATED
        override val changedFields = setOf("validation")
        override val expectedVersion = null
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

