plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    jvm()

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
        wasmJsMain.dependencies {
            implementation(libs.kotlinx.browser.wasmjs)
        }
    }
}
