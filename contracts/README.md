# Contracts v1 (A0)

Single source of truth for cross-module interfaces and data models. See `docs/PLAN.md` §8 and §12.

- **Kotlin interfaces + data models:** `*.kt` in this folder (Kotlin Multiplatform-ready, no Android dependencies).
- **Fakes:** `Fakes.kt` — in-memory implementations every agent can use before real modules land.
- **JSON Schemas:** `schemas/` — generated from the data models; used by `.ftbk` validation (A5), import (A12), and CI (A10).
- **Shared constants:** `Categories.kt` (default taxonomy), `Review.kt` (reason codes), `Thresholds.kt` (confidence defaults).

Rules:
- Contract changes require an RFC (`/docs/rfcs`). Breaking changes bump the contract version and need a migration note.
- Money is **integer paise** (`Long` minor units). Never `Float`/`Double` for money.
- Timestamps are UTC `Instant`; original timezone kept in `occurredTz` (IANA name).
- IDs are UUID strings, stable across backup/restore.
- Every automated decision carries a human-readable `explanation`.

Status: **starter v1** — A0-002/A0-003 to finalize in M0. Agents may build against these with fakes immediately.
