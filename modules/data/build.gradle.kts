@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
// FinTrack module :modules:data — see README.md for owner and tasks.
// Depends ONLY on :contracts. Never on another module's internals.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }
    androidTarget {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":contracts"))
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            // Audited SQLCipher build; all crypto remains inside libsodium/SQLCipher/Android Keystore.
            implementation(libs.sqlcipher.android)
            // Required on the compile classpath: androidx.sqlite.db.SupportSQLiteDatabase is a public supertype of SQLCipher's database handle.
            api(libs.androidx.sqlite)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "fintrack.data"
    compileSdk = 34
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    defaultConfig {
        minSdk = 26
    }
}
