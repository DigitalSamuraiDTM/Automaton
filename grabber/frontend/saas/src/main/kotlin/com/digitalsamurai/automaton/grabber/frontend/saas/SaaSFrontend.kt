package com.digitalsamurai.automaton.grabber.frontend.saas

import com.digitalsamurai.automaton.grabber.AutomatonGrabber
import com.digitalsamurai.automaton.grabber.GrabberFrontendsScope
import com.digitalsamurai.automaton.grabber.storage.saas.mongo.SaaSMongoStorageMeta
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

/**
 * Configures the SaaS frontend through the Automaton API.
 *
 * @param grabber configured Grabber instance used by HTTP operations.
 * @param frontendScope frontend configuration.
 * @return configured SaaS frontend.
 */
public fun GrabberFrontendsScope.saas(
    grabber: AutomatonGrabber<SaaSMongoStorageMeta>,
    frontendScope: SaaSFrontend.() -> Unit = {},
): SaaSFrontend {
    return SaaSFrontend(grabber).apply(frontendScope)
}

public class SaaSFrontend internal constructor(
    private val grabber: AutomatonGrabber<SaaSMongoStorageMeta>,
) {

    public var port: Int = 8080
    public var metadata: GrabberRestMetadata = GrabberRestMetadata()

    private val engine = embeddedServer(Netty, port = port) {
        automatonGrabberRest(grabber, metadata)
    }

    /**
     * Starts the HTTP frontend and blocks until the server stops.
     *
     * @return Unit after the frontend stops.
     */
    public fun start() {
        engine.start(wait = true)
    }
}
