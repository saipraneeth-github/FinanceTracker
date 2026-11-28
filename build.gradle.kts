// FinTrack root build (A0-001). Owner: A0.
// Kotlin Multiplatform for shared logic; Android app shell in :app.

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.android.application) apply false
}

tasks.register("checkContracts") {
    description = "Validate contracts: JSON schemas parse, corpus files are valid JSON."
    group = "verification"
    doLast {
        // Real validation runs in CI via tools/validate.py; this task is a placeholder hook.
        println("Contracts check: see tools/validate.py and CI.")
    }
}
