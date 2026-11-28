// FinTrack Android app shell (A6). Owner: A6.
// No INTERNET permission. Auto Backup disabled (allowBackup=false, fullBackupContent scoped).
plugins {
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.android.application)
}

android {
    namespace = "fintrack.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "in.fintrack.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-m0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Signing is configured in CI via secrets (see A0-009 / A9). Debug builds use the debug key.
        }
    }
}

dependencies {
    implementation(project(":contracts"))
    implementation(project(":modules:ingestion"))
    implementation(project(":modules:parser"))
    implementation(project(":modules:categorizer"))
    implementation(project(":modules:review"))
    implementation(project(":modules:data"))
    implementation(project(":modules:budget"))
    implementation(project(":modules:goals"))
    implementation(project(":modules:reports"))
    implementation(project(":modules:reconcile"))
    implementation(project(":modules:security"))
    implementation(project(":design-system"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.workmanager.ktx)
}
