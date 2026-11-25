package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.frontend.openapi.file.OpenApiFileFrontend
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta

internal data class GrabberRestContext(
    val grabber: AutomatonGrabber<SaaSMongoStorageMeta>,
    val metadata: GrabberRestMetadata,
    val openApiFrontend: OpenApiFileFrontend<SaaSMongoStorageMeta>,
)
