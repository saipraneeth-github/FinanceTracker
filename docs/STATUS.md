# FinTrack Status Log

Newest entries first. Every agent appends after each work session (see CONTRIBUTING §7).

## 2026-11-28, A0 (scaffold)
- Done: Repo scaffolded from the 18 planning files (PLAN, CONTRIBUTING, CODEOWNERS, ftbk-spec, threat model, tasks A0–A12). Added LICENSE (Apache-2.0), CODE_OF_CONDUCT.md, SECURITY.md draft, .gitignore, PR template, contracts v1 starter (Kotlin interfaces + data models + fakes), JSON Schema starters, Hindi/English string starters, kickoff checklist, and placeholder folders for all modules, template-packs, test-corpus, locales, and tools.
- Next: A0-001 Gradle/KMP layout; A0-002 contracts review; A10-001 CI skeleton; A5-001 schema draft; A6-001 design system; A9-001 threat model review.
- Blocked by: none
- Ideas / RFCs proposed: none yet. First RFCs expected: regex engine choice (A2), SQLCipher + libsodium bindings (A5/A9).
- Assumptions made: (1) `.ftbk` uses a random DEK wrapped by passphrase (Argon2id → XChaCha20-Poly1305) and optionally by an X25519 sealed box to a recovery public key, so one printed 24-word key opens every backup — per the updated spec in `docs/formats/ftbk-spec.md` §5. (2) All bank sender IDs/formats are `needs-real-sample` until the owner supplies redacted real samples; no synthetic sample is presented as real. (3) Working name "FinTrack" kept; repo name "FinanceTracker" is the GitHub slug.
- Open questions for the owner:
  1. **Redacted real SMS samples (highest value):** please collect 20–30 redacted samples per institution (SBI, HDFC, ICICI, Axis, Kotak banks + cards) and add them via the intake process in `test-corpus/README.md`. Until then all packs stay `needs-real-sample`.
  2. Confirm or change any default in PLAN §2 (especially backup encryption, auto-backup retention, recovery key).
  3. Replace `@YOUR_GITHUB_USERNAME` / `@YOUR_ORG` placeholders in CODEOWNERS and create the GitHub repo + branch protection.
  4. **Legal review required:** have a qualified lawyer review the privacy notice and DPDP Act, 2023 compliance statements before any public launch (see threat model §5.6 and PLAN §4). This is a launch blocker.
  5. Confirm F-Droid / direct APK distribution as primary channel (Play SMS policy risk).
