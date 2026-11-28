// FinTrack design system (A6-001). Owner: A6.
// Plain Android library for now; Jetpack Compose will be introduced with the design tokens.
plugins {
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.android.library)
}

android {
    namespace = "fintrack.designsystem"
    compileSdk = 34
    defaultConfig {
        minSdk = 26
    }
}

dependencies {
    api(project(":contracts"))
}
