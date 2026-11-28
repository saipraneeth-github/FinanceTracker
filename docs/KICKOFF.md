# FinTrack Kickoff Checklist (M0 → M1)

Use this to start agents in parallel. Each agent claims its task in `/tasks/<ID>.md` first (Status → In progress, Claimed by → your ID) on branch `agent/<ID>/<slug>`.

## Day 1–2 (M0, week 1)

- [x] **A0-001** Gradle multi-module + Kotlin Multiplatform layout (`settings.gradle.kts`, pinned catalog, `:app` shell without INTERNET) — **CI green** (`.github/workflows/ci.yml`). ADR 0001.
- [x] **A0-002** Contracts v1 published in `/contracts` (KMP layout, fakes, `commonTest` smoke suite).
- [x] **A0-003** JSON Schemas for all records + `.ftbk` manifest in `/contracts/schemas` (on-disk conventions documented).
- [ ] **A0-004** Branch protection + CODEOWNERS placeholders replaced — **owner action** (PR template, STATUS, RFC/ADR folders done).
- [x] **A0-005** Default category taxonomy + reason-code enum as shared contract constants (`Categories.kt`, `Review.kt`).
- [x] **A10-001** CI skeleton: repo checks (PII, schemas, packs, no-INTERNET gate) + Gradle `check assembleDebug` + contracts `jvmTest` — **CI green**.
- [x] **A10-002 / A10-003** Synthetic corpus v1 — 45 items `test-corpus/india/corpus.ndjson` (synthetic only; OTP/promo/spam drop cases; lakh grouping; multipart; Hindi; emoji; multi-currency).
- [x] **A10-004** PII scanner (`tools/validate.py`) + CI gate. (Automatic redaction check for intake samples pending owner samples.)
- [x] **A5-001** DB schema draft (integer paise, UTC timestamps) — `DatabaseSchema.kt`, `docs/data-schema.md`; SQLCipher wiring remains A5-002.
- [x] **A6-001** Design system tokens + amount component (sign + icon, never color alone) — light/dark themes, `AmountFormatter`/`AmountText`, unit tests.
- [x] **A9-001** Threat model review — v1.0 reviewed 2026-11-28; Google Play-first decision recorded; privacy/DPDP legal review still pending.

## Week 2–3 (M1)

- [ ] A1 ingestion + filter (OTP/promo drop, backfill, receiver)
- [ ] A2 parser engine + example pack runner against corpus
- [ ] A5 DB + repositories + SQLCipher
- [ ] A6 ledger screens on fakes
- [ ] A10 corpus CI runner (execute pack tests against corpus)
- [ ] A0-006 end-to-end harness (SMS → filter → parse → categorize → reconcile → ledger/queue)

## Owner actions (do in parallel)

1. Collect 20–30 **redacted** real SMS samples per institution → `/test-corpus` (see `test-corpus/README.md`). Synthetic only until then.
2. PLAN §2 defaults confirmed unchanged by owner (2026-11-28).
3. Create GitHub repo settings, replace CODEOWNERS placeholders, enable branch protection + required CI.
4. Arrange **legal review** of the privacy notice (EN + HI drafts in `docs/privacy/notice*.md`) and DPDP Act compliance before public launch.
5. **Google Play chosen as primary distribution channel** — SMS Permissions Declaration + core-functionality justification required (A9-013); F-Droid/direct APK fallback if Play rejects.

## Rules for every agent

- Contract first. Never import another module's internals.
- Money = integer paise. Timestamps = UTC. Every automated decision = explanation string.
- Synthetic data only. Never invent bank sender IDs/formats. Mark `needs-real-sample`.
- No INTERNET permission. No custom crypto. No credentials ever requested.
- Small PRs (< ~400 lines), one task per PR, CI green, STATUS.md appended.
- Run `python3 tools/validate.py && python3 tools/check_no_internet.py` before every PR.
