plugins {
    id("org.jetbrains.kotlin.multiplatform")
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvmToolchain(25)
    jvm()

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.foundation)
            implementation(compose.components.resources)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.gravity.ui)
            implementation(projects.saas.client.core.logging)
            implementation(projects.saas.client.core.navigation)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.ui.test)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
            implementation("org.junit.jupiter:junit-jupiter:${libs.versions.junit.jupiter.get()}")
            implementation("org.junit.platform:junit-platform-launcher:${libs.versions.junit.jupiter.get()}")
        }
    }
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()
}
