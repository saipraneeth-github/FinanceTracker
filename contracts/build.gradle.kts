// FinTrack contracts module (A0-002/003/005). Owner: A0.
// Pure Kotlin Multiplatform: KMP android library consumers get it as an AAR, JVM tools (fintrack-cli) as a jar.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    jvm()
    androidTarget()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "fintrack.contracts"
    compileSdk = 34
    defaultConfig {
        minSdk = 26
    }
}
