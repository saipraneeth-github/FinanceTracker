# FinTrack Threat Model

- Owner: A9 (Security and Privacy)
- Status: Draft v1.0. Review at each milestone and whenever a permission, dependency, or data flow changes.
- Method: asset and actor analysis with STRIDE-style threat enumeration.
- Related: [PLAN.md](../PLAN.md), [.ftbk spec](../formats/ftbk-spec.md)

> This is an engineering document, not legal advice. Have counsel review the privacy notice and compliance statements before public release.

## 1. System Summary

FinTrack runs entirely on an Android phone. It reads bank and credit-card SMS (with the user's permission), stores a ledger in an encrypted local database, and can export or back up data to files the user chooses. In the MVP the app has **no INTERNET permission**, no accounts, and no server.

## 2. Assets

| ID | Asset | Sensitivity |
|---|---|---|
| AS1 | Ledger data (transactions, balances, merchants, accounts) | High: reveals finances and habits |
| AS2 | Redacted source messages (and raw bodies if the user opts in) | High |
| AS3 | Local DB encryption key (SQLCipher key wrapped by Android Keystore) | Critical |
| AS4 | Backup files (`.ftbk`) and exports (CSV, JSON, XLSX, PDF, OFX) | High |
| AS5 | Backup passphrase, cached key-encryption key, and recovery key | Critical |
| AS6 | Template packs and rules (integrity) | Medium: tampering could cause wrong parsing |
| AS7 | App binary and release signing key | Critical: integrity of everything |
| AS8 | User trust and consent records | High |

## 3. Actors and Trust Boundaries

| Actor | Description |
|---|---|
| T1 | Casual snooper with brief access to an unlocked phone (family, colleague) |
| T2 | Thief or finder with a locked phone |
| T3 | Another app on the device (malicious or over-privileged) |
| T4 | Attacker who sends crafted SMS (spoofed bank messages, promotional spam) |
| T5 | Attacker who supplies a crafted file (backup, CSV, OFX, template pack, statement PDF) |
| T6 | Storage or cloud provider that holds backup files the user placed in a synced folder |
| T7 | Malicious or careless contributor (supply chain, malicious pack, risky dependency) |
| T8 | The user themselves (lost passphrase, accidental plaintext export, over-sharing) |
| T9 | Rooted device or full-device compromise |

**Trust boundaries:** (1) SMS inbox to app, (2) app to files it writes or reads, (3) app to other apps through share intents and file pickers, (4) app binary supply chain (build to release), (5) contributor input into the repository.

**Out of scope:** attacks that need a fully compromised OS or hardware (T9 beyond the mitigations below), nation-state adversaries, and the security of third-party cloud apps that sync the user's chosen folder.

## 4. Data Flow and Lifecycle

| Data | Created | Stored where | Encrypted? | Leaves device? | Deleted when |
|---|---|---|---|---|---|
| Raw SMS body (financial) | On receipt or backfill | Memory only, unless the user opts in to store it | Opt-in copy is encrypted | Never automatically | After processing, or when the user deletes data |
| Raw SMS body (OTP, promo, personal) | On receipt | **Never stored**, dropped in memory | n/a | No | Immediately |
| Redacted body | After parse | Local DB | Yes (SQLCipher) | Only inside user-initiated backup or export | With data deletion |
| Ledger | After parse or manual entry | Local DB | Yes | Only via user-initiated backup or export | With data deletion |
| DB key | At install | Android Keystore (wrapped) | Yes | No | App data wipe |
| Backup or export file | User or schedule | User-chosen folder | `.ftbk` yes; plain exports no | Only if the user's folder is synced or the file is shared | User deletes the file |
| Sample reporter snippet | User action | Share sheet | Redacted | Only if the user shares it | n/a |

## 5. Threat Register

Severity: H = high, M = medium, L = low. "Owner" is the agent responsible for the mitigation.

### 5.1 Data at rest

| ID | Threat | Actor | Sev | Mitigation | Owner | Residual risk |
|---|---|---|---|---|---|---|
| D1 | Thief reads the database from storage | T2 | H | SQLCipher encryption. Random key wrapped by Android Keystore. Auto Backup disabled. | A5, A9 | Low on modern hardware-backed devices |
| D2 | Snooper opens the app on an unlocked phone | T1 | M | Optional PIN or biometric app lock. Auto-lock timeout. Hide balances option. | A6, A9 | User must enable the lock |
| D3 | Sensitive screens captured by screenshots, recents thumbnails, or screen recording | T1, T3 | M | `FLAG_SECURE` on sensitive screens (user-toggleable) and a blank recents thumbnail. | A6 | Low |
| D4 | Raw SMS text stored unnecessarily | T2, T3 | H | Store the redacted body only by default. Raw text is opt-in and encrypted. OTPs and non-financial messages are never persisted. | A1, A9 | Low |
| D5 | Sensitive data leaks through logs, crash reports, or analytics | T3, T7 | H | No analytics or network. Logging policy (§7) and a CI log scan. Crash data stays local. | All, A10 | Low |
| D6 | Data left in caches or temp files after export, import, or restore | T3 | M | Temporary files in app-private storage, deleted on completion or failure. Startup sweep. | A5 | Low |
| D7 | Clipboard exposure (copying amounts, IDs, recovery words) | T3 | M | Never auto-copy secrets. The recovery key is shown, not copied, and the UI warns. | A6 | Low |

### 5.2 Backups and exports

| ID | Threat | Actor | Sev | Mitigation | Owner | Residual risk |
|---|---|---|---|---|---|---|
| B1 | Backup file stolen or read by cloud provider | T6, T2 | H | Mandatory passphrase encryption (Argon2id, then data key, then XChaCha20-Poly1305 streaming). Passphrase strength meter. | A5, A9 | A weak passphrase can be brute-forced offline |
| B2 | Lost passphrase means permanent data loss | T8 | M | Clear warning, optional 24-word recovery key, post-backup test-restore prompt. | A6, A5 | By design when no recovery key exists |
| B3 | Recovery key exposed (photo, cloud notes) | T8, T6 | H | Warning at creation. Shown once. Advise paper storage. | A6, A9 | User behavior |
| B4 | Accidental plaintext export shared | T8 | H | Encrypted is the default. Plain formats show a warning and a "contains personal data" file label. Redacted source text by default. | A5, A6 | Residual user risk |
| B5 | Backup tampering or corruption | T5, T6 | M | Authenticated encryption, per-chunk authentication, final-tag truncation check, checksums, and verify-after-write. | A5 | Low |
| B6 | Hostile backup file attacks the reader (zip bomb, path traversal, huge KDF parameters) | T5 | H | Entry allowlist, size and ratio limits, KDF bounds, schema validation, and fuzz tests. | A5, A10 | Low |
| B7 | Cached passphrase-derived key for scheduled backups is stolen | T9, T3 | M | Cache the derived key (not the passphrase) in Keystore-protected storage. Opt-in, and removable. | A5, A9 | Rooted device risk |
| B8 | Spreadsheet formula injection through exported CSV or XLSX (merchant text like `=CMD(...)`) | T4, T5 | M | Prefix cells beginning with `=`, `+`, `-`, `@`, tab, or CR with `'` (or equivalent) in exports. | A5 | Low |
| B9 | Old backups keep working with a compromised old passphrase | T8 | L | UI states that changing the passphrase affects only new backups. | A6 | Accepted |

### 5.3 Inputs (SMS, files, packs)

| ID | Threat | Actor | Sev | Mitigation | Owner | Residual risk |
|---|---|---|---|---|---|---|
| I1 | Spoofed bank SMS injects fake transactions | T4 | M | Match the verified sender suffix. Unknown senders go to Needs Attention (`UNKNOWN_SENDER`). Show the source message and explanation for every transaction. | A1, A2, A4 | A spoofed sender that shares a known header may pass, so confidence thresholds and review remain |
| I2 | Phishing or scam SMS parsed as financial | T4 | L | The parser never follows links. Messages with links and unknown senders are flagged. The app never opens URLs from SMS. | A1, A2 | Low |
| I3 | Malicious template pack causes ReDoS (catastrophic regex) | T7, T5 | H | Packs are data only (no code). Use a linear-time regex engine or enforce per-match timeouts. Pack linter rejects risky patterns. | A2 | Low |
| I4 | Malicious or malformed CSV, OFX, or PDF crashes importer or injects data | T5 | M | Strict parsers, size limits, dry-run preview, no external entity resolution in XML (OFX), no script execution, import undo. | A12 | Low |
| I5 | Parser silently misreads an amount | T4, bug | H | Confidence thresholds, ask-don't-guess routing, corpus accuracy gate, integer minor units, and explanations. | A2, A10 | Low to medium. Mitigated by review |
| I6 | Prompt-injection style text inside SMS if any AI feature is added later | T4 | M | No LLM use on message content in MVP. Any future ML runs on-device and cannot take actions. Requires an RFC. | A0, A9 | n/a for MVP |

### 5.4 Other apps, permissions, and platform

| ID | Threat | Actor | Sev | Mitigation | Owner | Residual risk |
|---|---|---|---|---|---|---|
| P1 | Over-broad permissions erode trust | T3, T8 | M | Request only what is needed (see §6). CI blocks new permissions without A9 approval. Just-in-time requests with an explanation. | A9, A10 | Low |
| P2 | Other apps read data through exported components or intents | T3 | M | Components not exported unless required. Explicit intents. Validate all inbound intents and URIs. | A6, A9 | Low |
| P3 | Share-sheet leaks data to a wrong app | T8, T3 | M | Share only user-initiated content. Show a preview. Use short-lived, scoped URI grants. | A6 | User choice |
| P4 | Notification listener reads more than intended | T3, T8 | M | Opt-in only. Filter to an allowlist of finance apps in code. Process in memory. Store nothing from other notifications. Explain clearly. | A12, A9 | Medium: the permission is powerful, so the design must show restraint |
| P5 | Accessibility service abuse | T3 | L | FinTrack never requests an accessibility service. Document this. | A9 | n/a |
| P6 | Rooted or compromised device | T9 | M | Best-effort only: Keystore hardware backing where available. Optional warning on rooted devices. No claim of protection. | A9 | Accepted |

### 5.5 Supply chain and project

| ID | Threat | Actor | Sev | Mitigation | Owner | Residual risk |
|---|---|---|---|---|---|---|
| S1 | Malicious or vulnerable dependency | T7 | H | Pinned versions, dependency review via RFC, vulnerability scanning, minimal dependencies, SBOM per release. | A9, A10 | Medium: needs ongoing attention |
| S2 | Malicious contribution (backdoor, new permission, network call) | T7 | H | CODEOWNERS and required reviews, small PRs, CI permission and network checks, manifest changes need A9 approval. | A0, A9 | Low |
| S3 | Tampered release binary | T7 | H | Signed releases, published checksums, reproducible builds where feasible, protected signing key (offline or CI secret with restricted access). | A9, A0 | Low to medium |
| S4 | Real personal data committed to the repo | T7, T8 | H | Synthetic-only corpus, redaction tool, CI PII scan, PR checklist. | A10 | Low |
| S5 | AI agents introduce insecure code or leak secrets | T7 | M | Same review gates as humans. Secret scanning in CI. No secrets in prompts or repo. | A0, A10 | Low |

### 5.6 Privacy and compliance

| ID | Threat | Mitigation | Owner |
|---|---|---|---|
| C1 | Processing without valid consent | Explicit, specific consent screen before any SMS access, in English and Hindi, with a plain statement of what is read and why. Consent can be withdrawn by revoking the permission and deleting data. | A9, A11 |
| C2 | No way to delete data | "Delete all data" in Settings removes the DB, keys, caches, and scheduled-backup configuration. It states that backup files the user saved elsewhere remain and must be deleted separately. | A5, A6 |
| C3 | Misleading privacy claims | The privacy notice states only what the code does. Claims are tested (for example no INTERNET permission). Update the notice with every data-flow change. | A9 |
| C4 | Play Store policy non-compliance for SMS | **Owner decision 2026-11-28: Google Play is primary.** Prepare the SMS Permissions Declaration with a core-functionality justification before any Play submission; keep F-Droid/direct APK as fallback if Play rejects the declaration. The app remains unusable without the user's own SMS grant, so the declaration must not overstate functionality. | A9, A0 |

## 6. Permissions Inventory

Any change to this table needs an RFC and A9 approval.

| Permission | Needed for | When requested | MVP? |
|---|---|---|---|
| `READ_SMS` | One-time backfill of past bank messages | Onboarding, after the explanation screen | Yes |
| `RECEIVE_SMS` | Processing new messages | Same | Yes |
| `POST_NOTIFICATIONS` (Android 13+) | Optional daily Needs Attention digest | Only when the user turns the digest on | Optional |
| `USE_BIOMETRIC` | Optional app lock | Only when the user turns app lock on | Optional |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (system settings flow) | Enriching UPI merchant names | Only if the user opts in (v0.5) | No |
| `INTERNET` | None | **Must not be present** | **Forbidden in MVP** |
| Broad storage access | None. Use the system file picker and scoped access | n/a | **Forbidden** |
| Contacts, location, camera, microphone | None | n/a | **Forbidden** |

Notes: scheduled backups use WorkManager and a folder chosen through the system picker (persisted URI permission), so no storage permission is needed.

## 7. Security Requirements

**Storage and keys**
- SR-1: The database is encrypted with SQLCipher. The key is random, generated at install, and wrapped with an Android Keystore key (hardware-backed where available).
- SR-2: `allowBackup=false` and data extraction rules exclude all app data.
- SR-3: Delete-all-data removes keys, DB, caches, and schedules.

**Messages**
- SR-4: OTP, promo, and personal messages are never written to disk, logs, or crash reports.
- SR-5: Only redacted bodies are stored by default. Raw bodies require opt-in and are encrypted.
- SR-6: The app never opens or follows links found in messages.

**Backups and exports**
- SR-7: Backups follow the `.ftbk` specification, using only audited cryptographic libraries.
- SR-8: Plain-text exports require explicit confirmation and carry a clear file label.
- SR-9: Exported CSV and XLSX neutralize formula injection.
- SR-10: Readers enforce all limits in the `.ftbk` spec and are fuzz tested.

**App behavior**
- SR-11: No INTERNET permission. CI fails the build if it appears in any merged manifest.
- SR-12: Components are not exported unless required, and inbound intents are validated.
- SR-13: Sensitive screens use `FLAG_SECURE` by default (user-toggleable) and blank the recents thumbnail.
- SR-14: Optional app lock uses the system biometric prompt with a PIN fallback, and a configurable timeout.

**Logging policy**
- SR-15: Logs contain only IDs, reason codes, counts, and timings. Never message text, amounts, merchants, account numbers, keys, or passphrases. CI scans logs and test output for these patterns.

**Supply chain**
- SR-16: Dependencies are pinned and scanned, and each release ships an SBOM and signed artifacts.
- SR-17: CI runs secret scanning and the PII scan on every PR.

## 8. Redaction Library (A9)

Used by the sample reporter, the redacted source-message store, and test-data tooling.

- Must remove or mask: account and card numbers (keep the last 4 only if configured), phone numbers, UPI IDs and VPAs, person names (heuristic), email addresses, OTPs, reference numbers (optional), and URLs.
- Must be deterministic and unit tested against a PII corpus with an expected recall target (set by A10, starting at 99% on synthetic data).
- Must fail closed: if unsure, mask.
- The UI always shows the user the redacted output before they share it.

## 9. Privacy Notice Requirements (A9 with A11)

The in-app notice, in English and Hindi, must say in plain language:
1. What is accessed (financial SMS only) and what is discarded (OTP, promo, personal).
2. That all data stays on the phone and that the app has no internet permission.
3. What is stored (ledger, redacted messages) and how it is protected.
4. What backups and exports contain and the user's responsibility for those files.
5. How to withdraw consent and delete all data.
6. That FinTrack does not provide financial advice and never asks for bank credentials.
7. A contact for privacy questions.

## 10. Security Testing Plan (A10 with A9)

| Test | Frequency |
|---|---|
| Permission and manifest check (no INTERNET, no new permissions) | Every PR |
| Log and PII scan | Every PR |
| Dependency vulnerability scan and secret scan | Every PR, plus weekly |
| Fuzzing: `.ftbk` reader, NDJSON, CSV, OFX, template matcher | Nightly |
| Backup tamper, truncation, hostile-file tests | Every PR |
| ReDoS check on all template packs | Every PR touching packs |
| Manual security review of crypto and key handling | Each milestone |
| Penetration-style review of exported components and intents | Before each public release |

## 11. Incident and Vulnerability Handling

- A9 creates `SECURITY.md` with a private reporting channel and a target response time.
- Confirmed vulnerabilities are fixed in a private branch, released with signed artifacts, and disclosed with a changelog entry and, where relevant, a note on which backups or exports are affected.
- Because there is no server, there is no breach of centrally held data. The notice should still tell users what to do if a backup file or phone is lost: change the passphrase, create a new backup, delete old copies.

## 12. Open Questions

1. Should a rooted-device warning block features, or only inform?
2. Should the optional raw-SMS storage be removed from the MVP to reduce risk?
3. Should the app offer a "decoy PIN" or "hide amounts" quick toggle?
4. Is an independent third-party security review feasible before the public release?

## 13. Review Log

| Date | Reviewer | Changes |
|---|---|---|
| (initial) | A9 | Draft v1.0 created |
| 2026-11-28 | A0 acting at owner direction | M0 review at owner request: Google Play chosen as primary channel (SMS Permissions Declaration + core-functionality justification required; F-Droid/direct APK fallback retained). Legal review of privacy notice and DPDP statements is still pending and remains a launch blocker. No mitigations weakened; `INTERNET` remains forbidden. A9-002 remains open until the network/permission check explicitly covers the Play merged-manifest path. Next milestone review must re-check Play declaration, DPDP wording, and any notification-listener design before v0.5. |
