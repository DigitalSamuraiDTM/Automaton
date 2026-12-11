plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.digitalsamurai.automaton.saas.client.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.digitalsamurai.automaton.saas"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
}

kotlin {
    dependencies {
        implementation(projects.saas.client.app)
        implementation(libs.androidx.activity.compose)
        implementation(libs.koin.core)
    }
}
