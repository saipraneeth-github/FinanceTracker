# FinTrack Status Log

Newest entries first. Every agent appends after each work session (see CONTRIBUTING §7).

## 2026-11-28, A5 (A5-003 phase 1 — CI pending)
- Context: PR #4 merged to main (c375e7e) while this batch was in flight; this branch carries it as the follow-up PR. Run 46156130975 green on main.
- Done: A5-003 phase 1 — strict row↔contract mappers (`ContractMappers.kt`, commonMain, no Android imports; integer minor units; ISO-8601 UTC; 0/1 booleans; loud `RowMappingException` on unknown enums/types; strict resolution codec), JVM unit tests (`ContractMappersTest.kt`), `SqlCipherLedgerRepository` (snapshot `observeTransactions/observeAccounts/observeReviewItems`, `upsertTransaction`, `upsertAccount`) and `SqlCipherReviewQueue` (enqueue/resolve; resolution→tx status for Confirm/Ignore; `createRule` accepted but not implemented — rule creation stays with the A3/A4 rule engine, never guessed). Observation is snapshot/refresh-based: screens call refresh() after writes or at startup; no background invalidation, no cross-process sync (single-process app, no network).
- Next: PR #5 CI verification (assembleDebug + jvmTest) before calling phase 1 done; A5-002 encrypted-open instrumented test still pending emulator/Robolectric decision by owner; repository wiring into A6 screens; A5-004 migrations.
- Blocked by: legal review (launch blocker); owner decisions (emulator CI vs Robolectric; Play declaration submission); real SMS samples.
- Ideas / RFCs proposed: contracts `_extra` preservation RFC (needed for lossless unknown-resolution restore at A5-006); resolution unknown-type policy currently fails loudly.
- Assumptions made: mapping fails loudly rather than guessing; snapshot Flow is sufficient for a single-process no-network app; FK violations surface as SQLiteConstraintException.
- Open questions for the owner: (1) Approve running the instrumented encrypted-open test in CI (emulator job or Robolectric) so A5-002 can be called done? (2) Should `createRule=true` eventually raise or be silently ignored? Current: accepted, not implemented, documented.

## 2026-11-28, A5/A6/A9 (pending actionable items — CI verification in progress)
- Done: Android SQLCipher integration draft (`SqlCipherDatabase`/`SqlCipherKeyStore`: random 256-bit DB key, Android Keystore AES-GCM wrapping, SQLCipher open + schema bootstrap, wipe path) using the maintained `net.zetetic:sqlcipher-android:4.5.4` artifact; `allowBackup=false` plus `data_extraction_rules.xml`/`backup_rules.xml`. App shell A6-002: plain-view navigation (Home/Transactions/Needs Attention/Settings) wired to contract fakes, EN+HI strings, Indian-grouped amounts, synthetic demo data only. A9-002: `tools/check_manifest_permissions.py` fails on forbidden/unapproved permissions and banned network surfaces; CI checks source and merged manifests — verified green in run 46149986746 (step 8). Unused WorkManager dependency was dropped because it injected WAKE_LOCK/FOREGROUND_SERVICE into the merged manifest. A9-013: Google Play SMS Permissions Declaration draft at `docs/play-store-declaration.md` (NOT submitted; legal review still pending).
- Next: A9 review of SQLCipher/Keystore implementation; encrypted-open test (A5-002 completion); on-device accessibility pass (A6-002 completion); repository wiring A5-003; SMS permission RFC before any M1 ingestion work; legal review before any public release.
- Blocked by: legal review (launch blocker); owner/A9 submission of Play Permissions Declaration; real SMS samples; CODEOWNERS/branch protection owner actions.
- Ideas / RFCs proposed: permission RFC will be required before adding READ_SMS/RECEIVE_SMS (A1/M1).
- Assumptions made: SQLCipher receives a high-entropy random key at first open; Keystore wrapping is standard AES/GCM (no custom primitives); raw SMS remains unpersisted by default; Play declaration is a draft only and not a claim of Play approval; demo UI uses synthetic data and fakes only.
- Open questions for the owner: confirm whether `READ_SMS`/`RECEIVE_SMS` RFC should be filed for M1 now, and confirm signing/release ownership ahead of Play submission (A0-009/A9-012/A9-013).

## 2026-11-28, A0/A5/A6/A9 (M0 gaps: data schema, design system, threat model)
- Done:
  - **A5-001:** `modules/data/src/commonMain/kotlin/fintrack/data/DatabaseSchema.kt` — physical schema v1 draft (integer `*_minor`, ISO-8601 UTC text, UUID-like IDs, FK/constraints/indexes, `schema_meta`, `settings`); `docs/data-schema.md` documents conventions and non-goals. SQLCipher/Keystore wiring remains A5-002.
  - **A6-001:** `design-system` — light/night color tokens, spacing/type/radius dimensions, `Theme.FinTrack`, `ic_amount_debit|credit|neutral`, `AmountFormatter` (integer paise, Indian grouping for INR, western grouping for other currencies, sign + icon always), accessible `AmountText` (TalkBack-friendly, never color alone), and JVM unit tests.
  - **A9-001:** `docs/privacy/threat-model.md` reviewed and kept current: Google Play-first decision (SMS Permissions Declaration + core-functionality justification; F-Droid/direct APK fallback), review log added, legal review still explicitly pending. PLAN, A0-009, A9-013 updated to match.
  - Owner answers applied: PLAN §2 defaults unchanged; no redacted real samples yet (synthetic-only remains); privacy/DPDP review not done; Play Store chosen as primary distribution channel; batch-several-tasks-per-PR workflow.
- Next: owner merge of this PR after CI; then A6-002 app shell navigation/wiring, A5-002 SQLCipher + Keystore, A9-002 Play merged-manifest network check, A1/A2 against synthetic corpus.
- Blocked by: launch remains blocked on **legal review** of the privacy notice and DPDP/threat-model statements. Real bank packs remain `needs-real-sample` until owner supplies redacted samples. CODEOWNERS placeholders/branch protection still owner actions.
- Ideas / RFCs proposed: none; Play-first is an owner decision recorded in PLAN/threat model, not an RFC.
- Assumptions made: Play submission will not be filed until the Permissions Declaration is drafted and reviewed; no notification listener/ML/LLM work in MVP; REDACTED user samples not required for M0 scaffolding; no legal approval is claimed anywhere.
- Open questions for the owner: none new. (Track redaction tool/A9-003 and Play declaration A9-013 before any release.)

## 2026-11-28, A0 (CI green on PR #2)
- Done: PR #2 went **fully green in CI** — repo checks, `gradle check assembleDebug`, and `:contracts:jvmTest`. Fixes below were all diagnosed without the Actions logs API (it is not reachable from the authoring sandbox, so CI prints high-signal failure lines as annotations): (1) root project no longer declares plugins — the AGP `application` artifact was on the parent classpath and broke `com.android.library` resolution (`InvalidPluginRequestException`); (2) `:modules:import` namespace renamed to `fintrack.imports` (`import` is a Java keyword); (3) `kotlin.time.Instant` does not exist in the Kotlin 2.0.20 stdlib (it ships in 2.1.x) — contracts now use `kotlinx-datetime` 0.6.2; (4) KMP common `compilerOptions` has no `jvmTarget` — set per target (`jvm{}`/`androidTarget{}`) with `@file:OptIn(ExperimentalKotlinGradlePluginApi::class)`; (5) `Instant.now()` is error-level deprecated in kotlinx-datetime 0.6.2 → `Clock.System.now()`; (6) added `gradle.properties` (`android.useAndroidX=true`, `nonTransitiveRClass`); (7) `actions/setup-java@v5`; (8) CI failure extractor narrowed to `What went wrong` / `^e: ` / `FAILED` task lines. Verified green twice in a row (runs 46132528422).
- Next: owner reviews PR #2; A2 parser engine + example pack runner against the corpus (A2/A10); owner supplies redacted real samples; CODEOWNERS/branch protection; PLAN §2 defaults confirmation; **lawyer review of `docs/privacy/notice*.md` and the threat model before any public launch**.
- Blocked by: owner actions (unchanged); real bank template packs remain `needs-real-sample`.
- Ideas / RFCs proposed: none new. ADR 0001 amended in spirit by the fixes above (details in PR #2 commits).
- Assumptions made: CI is the build verifier until a real JDK/Gradle/Android SDK environment is available; Gradle wrapper still deferred (ADR 0001).
- Open questions for the owner: (unchanged — see entry below.)

## 2026-11-28, A0 (M0 build)
- Done:
  - Gradle multi-module layout: `settings.gradle.kts`, root `build.gradle.kts`, pinned version catalog (Kotlin 2.0.20, AGP 8.5.2, Gradle 8.10.2 in CI, compileSdk 34 / minSdk 26), KMP (`jvm()` + `androidTarget()`) contracts + 11 modules, Android app shell (no INTERNET permission, `allowBackup=false`), design-system module. ADR 0001 records the decisions (incl. no wrapper JAR yet).
  - **A0-002/A0-005:** Contracts v1 moved to KMP source layout with a commonTest smoke suite (taxonomy uniqueness, threshold order, reason-code labels, fake behavior). CI runs `:contracts:jvmTest`.
  - **A0-003:** JSON Schemas for all records (account, transaction, source_message, merchant, category, rule, budget, goal, review_item, import_batch, template_pack) + `.ftbk` manifest; on-disk enum/field conventions documented in `contracts/schemas/README.md`.
  - **A10-001:** `.github/workflows/ci.yml` — repo checks (PII scan, schemas/NDJSON, pack lint, no-INTERNET gate) + Gradle `check assembleDebug`.
  - **A10-002/A10-003:** Synthetic corpus v1: `test-corpus/india/corpus.ndjson` — 45 items, `origin: synthetic`, fictional senders only (VM-EXBANK/VM-EXCARD/VM-EXWALLET), covering debits, credits, UPI, card, ATM, NEFT/IMPS/RTGS, standing instructions, EMI, refunds, reversals, failed txn, balance-only, OTPs/promos/spam (drop), own-account transfer, duplicates, multipart, Hindi, emoji, date variants, lakh/Indian grouping, multi-currency, empty body. `test-corpus/india/item.schema.json` + `tools/validate.py` gate them.
  - **A10-004:** `tools/validate.py` (PII scan: Aadhaar/PAN/Indian mobile/card-like/email + schema & pack checks) and `tools/check_no_internet.py` — both run clean and were negative-tested locally. Python 3.11/3.12 verified.
  - Privacy notices drafted, plain language, EN + HI: `docs/privacy/notice.md`, `docs/privacy/notice_hi.md` — **DRAFT, lawyer review required before launch** (tracked, launch blocker).
- Next: get CI green on the PR; owner supplies redacted real samples; A2 implements the parser engine against the synthetic example pack; A6 starts Compose UI in M1; add Gradle wrapper from a real dev machine.
- Blocked by:
  - No JDK/Gradle/Android SDK/network access to Maven Central, Google or plugins.gradle.org in this authoring sandbox — the Gradle build **cannot be run locally here**. First green CI run is the proof of `check assembleDebug`.
  - Owner: 20–30 redacted real SMS samples per institution; CODEOWNERS placeholder replacement + branch protection; PLAN §2 confirmation; **lawyer review** of the privacy notice and threat model before public launch.
- Ideas / RFCs proposed: ADR 0001 (build/CI/conventions). No product RFCs yet.
- Assumptions made: (1) On-disk JSON enums are snake_case lowercase (UPPER_SNAKE Kotlin constants, `@SerialName` to be added with serialization wiring — A5). (2) `reasonCode` stays UPPER_SNAKE on disk. (3) Hindi corpus item and Hindi financial parsing are P2 (Hindi templates land with the Hindi UX milestone). (4) Counts in `.ftbk` manifest remain unauthenticated until payload is verified — unchanged from spec.
- Open questions for the owner:
  1. **Redacted real SMS samples (highest value):** please collect 20–30 redacted samples per institution (SBI, HDFC, ICICI, Axis, Kotak banks + cards) via `test-corpus/README.md`. Until then all packs stay `needs-real-sample`.
  2. Confirm or change any default in PLAN §2 (backup encryption, auto-backup retention, recovery key).
  3. Replace `@YOUR_GITHUB_USERNAME` / `@YOUR_ORG` in CODEOWNERS; create GitHub repo settings + branch protection.
  4. **Legal review required:** privacy notice (EN + HI drafts ready) and DPDP Act 2023 statements before any public launch.
  5. Confirm F-Droid / direct APK as primary channel (Play SMS policy risk).

## 2026-11-28, A0 (scaffold)
- Done: Repo scaffolded from the 18 planning files (PLAN, CONTRIBUTING, CODEOWNERS, ftbk-spec, threat model, tasks A0–A12). Added LICENSE (Apache-2.0), CODE_OF_CONDUCT.md, SECURITY.md draft, .gitignore, PR template, contracts v1 starter (Kotlin interfaces + data models + fakes), JSON Schema starters, Hindi/English string starters, kickoff checklist, and placeholder folders for all modules, template-packs, test-corpus, locales, and tools.
- Next: A0-001 Gradle/KMP layout; A0-002 contracts review; A10-001 CI skeleton; A5-001 schema draft; A6-001 design system; A9-001 threat model review.
- Blocked by: none
- Ideas / RFCs proposed: none yet. First RFCs expected: regex engine choice (A2), SQLCipher + libsodium bindings (A5/A9).
- Assumptions made: (1) `.ftbk` uses a random DEK wrapped by passphrase (Argon2id → XChaCha20-Poly1305) and optionally by an X25519 sealed box to a recovery public key, so one printed 24-word key opens every backup — per the updated spec in `docs/formats/ftbk-spec.md` §5. (2) All bank sender IDs/formats are `needs-real-sample` until the owner supplies redacted real samples; no synthetic sample is presented as real. (3) Working name "FinTrack" kept; repo name "FinanceTracker" is the GitHub slug.
- Open questions for the owner: (see questions 1–5 in the entry above.)
