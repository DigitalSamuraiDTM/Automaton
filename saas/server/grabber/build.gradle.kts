plugins {
    alias(libs.plugins.kotlinJvm)
    application
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation(projects.grabber.frontend.saas)
    implementation(projects.grabber.api)
    implementation(projects.grabber.storage.saas.mongo)

    implementation(libs.logback)
}

application {
    mainClass.set("com.digitalsamurai.automaton.saas.server.grabber.ApplicationKt")
}
