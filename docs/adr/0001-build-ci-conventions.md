# ADR 0001: Build system, on-disk enum convention, and CI gates

- Status: Accepted
- Date: 2026-11-28
- Decider: A0
- Affected: all modules

## Context

M0 requires a build layout that (a) keeps `:contracts` pure and reusable by both the Android
app and a desktop CLI, (b) lets agents build in parallel, and (c) enforces the privacy gates
(P1: no INTERNET permission) automatically. The 18 planning files pinned the product decisions;
the build mechanics were open.

## Decisions

1. **Gradle multi-module, Kotlin Multiplatform.** `settings.gradle.kts` includes `:contracts`,
   eleven `:modules:*`, `:app`, and `:design-system`. Every KMP module targets `jvm()` and
   `androidTarget()`. `:app` is a plain `com.android.application` module.
2. **`:contracts` depends on nothing** except `kotlinx-coroutines-core` (fakes) and `kotlin-test`.
   Modules depend **only** on `:contracts`. Dependency direction is one-way; a module importing
   another module's internals is a CI-blockable defect (enforced by review + future lint rule).
3. **On-disk JSON conventions (A0-003).** Field names are camelCase as in the Kotlin models;
   money is integer `...Minor`; timestamps ISO 8601 UTC; **enums are snake_case lowercase on disk**
   (`debit`, `pending_review`), with `reasonCode` stored as UPPER_SNAKE. Kotlin models must use
   `@SerialName` to match when serialization is added. Unknown fields are preserved via `_extra`
   (ftbk-spec §6.1). Recorded in `contracts/schemas/README.md`.
4. **CI is the integration verifier.** `.github/workflows/ci.yml` runs on every PR and push to
   `main`: a repo-checks job (Python `tools/validate.py`: PII scan, JSON Schema + NDJSON corpus
   validation, template-pack lint; `tools/check_no_internet.py`: manifest permission gate) and
   Gradle jobs (`check assembleDebug`, `:contracts:jvmTest`) on `ubuntu-latest` with Temurin 21
   and Gradle 8.10.2. GitHub runners provide the Android SDK (platform 34), which this repository
   cannot use in its local sandbox; **local verification here is limited to the Python gates**,
   and the first green CI run is the proof for the Gradle path.
5. **No Gradle wrapper committed yet.** The wrapper JAR cannot be fetched in the authoring
   environment; `setup-gradle` pins Gradle 8.10.2 in CI. Add the wrapper (`gradle wrapper`) once a
   developer machine has Gradle, or via a small PR.
6. **Module build files are uniform.** Each KMP module: KMP + android library plugins,
   `namespace = "fintrack.<module>"`, `compileSdk = 34`, `minSdk = 26`, dependency only on
   `project(":contracts")`.

## Consequences

- Every PR must keep `tools/validate.py` and the no-INTERNET gate green before review.
- Contract changes still require an RFC; this ADR only fixes mechanics.
- Kotlin models need `@SerialName` before the first NDJSON writer lands (A5) — tracked in
  `contracts/schemas/README.md`.

## Alternatives considered

- **Plain Kotlin/JVM modules instead of KMP.** Rejected: the Android app cannot consume them,
  and the plan calls for KMP-ready shared logic from day one.
- **Compose Multiplatform now.** Rejected: premature; the design system (A6) owns that decision
  in M1.
- **Committing a hand-assembled wrapper JAR.** Rejected: unauditable binary; CI-pinned Gradle
  is cleaner until the wrapper can be generated locally.
