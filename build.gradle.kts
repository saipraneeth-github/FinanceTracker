// FinTrack root build (A0-001). Owner: A0.
// Kotlin Multiplatform for shared logic; Android app shell in :app.

// No plugins in the root project. The Android Gradle Plugin application and library live in the
// same artifact; declaring `apply false` in the root would put AGP on the parent classpath
// with an unknown version, which breaks `com.android.library` resolution in subprojects
// ("plugin is already on the classpath with an unknown version"). Each module applies its own
// plugins with versions from the version catalog.

tasks.register("checkContracts") {
    description = "Validate contracts: JSON schemas parse, corpus files are valid JSON."
    group = "verification"
    doLast {
        // Real validation runs in CI via tools/validate.py; this task is a placeholder hook.
        println("Contracts check: see tools/validate.py and CI.")
    }
}
