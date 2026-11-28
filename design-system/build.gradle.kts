// FinTrack design system (A6-001). Owner: A6.
// Plain Android library for now; Jetpack Compose will be introduced with the design tokens.
plugins {
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.android.library)
}

android {
    namespace = "fintrack.designsystem"
    compileSdk = 34
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        minSdk = 26
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":contracts"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
