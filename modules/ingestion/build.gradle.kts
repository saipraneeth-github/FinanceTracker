// FinTrack module :modules:ingestion — see README.md for owner and tasks.
// Depends ONLY on :contracts. Never on another module's internals.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    jvm()
    androidTarget()

    sourceSets {
        commonMain.dependencies {
            api(project(":contracts"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "fintrack.ingestion"
    compileSdk = 34
    defaultConfig {
        minSdk = 26
    }
}
