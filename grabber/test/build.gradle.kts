plugins {
    alias(libs.plugins.kotlinJvm)
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    testImplementation(projects.grabber.api)
    testImplementation(projects.grabber.representation)
    testImplementation(projects.grabber.frontend.openapiFile)
    testImplementation(projects.grabber.storage.saas.mongo)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    testImplementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.mongodb.driver.kotlin.coroutine)
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}
