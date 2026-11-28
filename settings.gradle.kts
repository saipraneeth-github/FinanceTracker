// FinTrack — Gradle multi-module layout (A0-001). Owner: A0.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "FinTrack"

include(
    ":contracts",
    ":modules:ingestion",
    ":modules:parser",
    ":modules:categorizer",
    ":modules:review",
    ":modules:data",
    ":modules:budget",
    ":modules:goals",
    ":modules:reports",
    ":modules:reconcile",
    ":modules:security",
    ":modules:import",
    ":app",
    ":design-system",
)
