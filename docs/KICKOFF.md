# FinTrack Kickoff Checklist (M0 → M1)

Use this to start agents in parallel. Each agent claims its task in `/tasks/<ID>.md` first (Status → In progress, Claimed by → your ID) on branch `agent/<ID>/<slug>`.

## Day 1–2 (M0, week 1)

- [ ] **A0-001** Scaffold Gradle multi-module + Kotlin Multiplatform layout, README, LICENSE, CODE_OF_CONDUCT (LICENSE + CoC already added; Gradle layout pending).
- [ ] **A0-002** Review contracts v1 in `/contracts` (interfaces + data models + fakes). Every agent builds against these with fakes on day 2.
- [ ] **A0-003** Generate JSON Schemas for all records in `/contracts/schemas` (starters added; A0 to finalize).
- [ ] **A0-004** Branch protection + CODEOWNERS placeholders replaced; PR template added (`.github/PULL_REQUEST_TEMPLATE.md`).
- [ ] **A0-005** Default category taxonomy + reason-code enum as shared constants (see `contracts/Categories.kt`, `contracts/Review.kt`).
- [ ] **A10-001** CI skeleton: build, unit tests, lint, pack tests, INTERNET-permission block (with A9).
- [ ] **A5-001** DB schema draft (integer paise, UTC timestamps).
- [ ] **A6-001** Design system tokens + amount component (sign + icon, never color alone).
- [ ] **A9-001** Threat model review (already at `docs/privacy/threat-model.md` v1.0 draft).
- [ ] **A1-001** `FakeMessageSource` replaying `/test-corpus` (unblocks A2–A4, A6).

## Week 2–3 (M1)

- [ ] A1 ingestion + filter (OTP/promo drop, backfill, receiver)
- [ ] A2 parser engine + P1 packs (all `needs-real-sample` until owner supplies redacted samples)
- [ ] A5 DB + repositories + SQLCipher
- [ ] A6 ledger screens on fakes
- [ ] A10 corpus v1 (`/test-corpus/india/`)
- [ ] A0-006 end-to-end harness (SMS → filter → parse → categorize → reconcile → ledger/queue)

## Owner actions (do in parallel)

1. Collect 20–30 **redacted** real SMS samples per institution → `/test-corpus` (see `test-corpus/README.md`). This is the single most valuable contribution.
2. Confirm/change PLAN §2 defaults.
3. Create GitHub repo, replace CODEOWNERS placeholders, enable branch protection.
4. Arrange **legal review** of privacy notice + DPDP compliance before public launch.

## Rules for every agent

- Contract first. Never import another module's internals.
- Money = integer paise. Timestamps = UTC. Every automated decision = explanation string.
- Synthetic data only. Never invent bank sender IDs/formats. Mark `needs-real-sample`.
- No INTERNET permission. No custom crypto. No credentials ever requested.
- Small PRs (< ~400 lines), one task per PR, CI green, STATUS.md appended.
