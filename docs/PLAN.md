# FinTrack: Master Plan v1.0 (India Edition)

> Status: Draft v1.0. Working name: FinTrack.
> Owner: A0 (Architect). Product decisions: the human project owner.
> Related: [CONTRIBUTING.md](../CONTRIBUTING.md) · [.ftbk spec](formats/ftbk-spec.md) · [Threat model](privacy/threat-model.md) · [/tasks](../tasks)

## 1. Vision and Principles

An open, private, on-device Android app that reads bank and credit-card SMS, builds a clean ledger automatically, and asks the user only about what it cannot figure out. All data stays on the phone. Everything can be exported or restored on a new phone from one encrypted file.

1. **Private by default.** No INTERNET permission in the MVP. OTPs and non-financial messages are never stored.
2. **Explainable (not opaque).** Every parse, category, and merge records a human-readable reason that the UI can show.
3. **Ask, don't guess.** Low confidence goes to the Needs Attention queue, never into the ledger silently.
4. **Learns from the user.** One correction can become a rule that fixes similar items.
5. **Contract-first modules.** Agents work in parallel against interfaces and fakes.
6. **Portable.** One file moves everything. Open formats let users leave at any time.
7. **Inclusive.** Accessible, localized, and usable on low-end phones.

## 2. Locked Decisions

| # | Topic | Decision | Source |
|---|---|---|---|
| 1 | Region | India (INR, lakh/crore formatting, UPI-heavy) | Owner |
| 2 | Institutions | See §5 | Owner |
| 3 | Currency | INR only, multi-currency ready in the data model | Default |
| 4 | Languages | English and Hindi at launch; i18n infrastructure for more | Default |
| 5 | Platform | Android only (iOS later via file import) | Default |
| 6 | Users | Public release, single user per install | Default |
| 7 | Profiles | One profile (multi-profile later) | Default |
| 8 | Minimum Android | Android 8.0 (API 26) | Default |
| 9 | Backup encryption | Passphrase mandatory; plaintext only behind a warning | Default |
| 10 | Backup location | System file picker (any folder, including cloud-synced); no network permission | Default |
| 11 | Auto backup | Weekly to a chosen folder, keep last 4 | Default |
| 12 | Backup content | Redacted SMS text only; raw text is opt-in | Default |
| 13 | Recovery | Optional 24-word recovery key; otherwise unrecoverable by design | Default |
| 14 | Export formats | `.ftbk`, JSON, CSV, XLSX, PDF, OFX/QIF, Firefly III CSV | Default |
| 15 | Import sources | CSV/Excel, OFX/QIF, statement templates; other apps via community profiles | Default |
| 16 | Business model | Free and open source | Default |
| 17 | License | Apache-2.0 | Default |
| 18 | App lock | Optional PIN or biometric | Default |
| 19 | Notifications | Daily Needs Attention digest, off by default | Default |
| 20 | Code host | GitHub | Default |
| 21 | Beta target | 8 weeks from kickoff | Default |

Any default can be changed by the owner. A change goes through an RFC and updates this table.

## 3. Scope

**MVP (v0.1, the 8-week beta)**
- Onboarding with a clear permission explanation
- SMS ingestion (backfill and live), financial-message filter, OTP and promo drop
- Parser engine with Priority 1 template packs
- Ledger with accounts, categories, merchants
- Needs Attention queue with rule learning
- Manual add and edit
- Monthly summary and category breakdown
- Encrypted local DB
- `.ftbk` backup and restore, auto backup, CSV and JSON export
- Budgets and goals (basic)
- English and Hindi, accessibility baseline

**v0.5**
- Priority 2 packs, notification listener (UPI app enrichment), recurring and subscription detection
- XLSX, PDF, OFX/QIF export; CSV and OFX import with the mapping wizard

**v1.0**
- Statement PDF import, reports and charts, template-pack contribution flow, full accessibility audit, Google Play release with SMS Permissions Declaration (F-Droid/direct APK fallback)

**v2 (not committed)**
- iOS via file import, optional end-to-end encrypted sync, split expenses, investments

## 4. Platform and Compliance (India)

- **SMS access is Android only.** Reading SMS needs `READ_SMS` and `RECEIVE_SMS`. Google Play restricts these for finance apps and may reject the app. **Decision (owner, 2026-11-28): Google Play is the primary distribution channel**, with a prepared SMS Permissions Declaration and core-functionality justification. Keep **F-Droid and direct APK as the fallback** if Play rejects or removes the declaration; never rely on a channel that cannot ship without permission approval.
- **Auto Backup is disabled** for app data. Keystore keys cannot move between devices, and silent cloud copies conflict with the privacy goal.
- **Privacy law.** India's Digital Personal Data Protection Act, 2023 may apply to a public release. On-device processing with no collection lowers the risk, but A9 must document: explicit consent, stated purpose, a deletion path ("Delete all data"), and a plain-language notice in English and Hindi. **Have a qualified lawyer review before public launch.** Verify the Act and its Rules as currently in force.
- **No credentials, ever.** The app never asks for net-banking passwords, full card numbers, CVV, or UPI PINs.
- **Disclaimer.** FinTrack is a tracking tool and gives no financial, tax, or legal advice.

## 5. Institutions and India-Specific Parsing

### 5.1 Template pack roadmap

| Priority | Type | Institutions |
|---|---|---|
| P1 (MVP) | Banks | SBI, HDFC, ICICI, Axis, Kotak |
| P1 (MVP) | Credit cards | HDFC, SBI Card, ICICI, Axis |
| P2 (v0.5) | Banks | PNB, Bank of Baroda, Canara, IDFC First, Yes Bank |
| P2 (v0.5) | Credit cards | Amex, Kotak |
| P3 (v0.5) | Wallets / UPI apps | Paytm, PhonePe, Google Pay, Amazon Pay |

**Wallet and UPI apps mostly show in-app notifications rather than SMS.** Bank SMS is the **source of truth** for money movement. An optional, opt-in notification listener (A12) can enrich the merchant name (for example "Paid to Swiggy"). A8 matches the two events into one transaction so nothing is counted twice. Wallet balance top-ups and payments get templates only where SMS exists.

### 5.2 Parsing requirements

- **Amounts:** `Rs.1,00,000.00`, `INR 450`, `₹450`, `Rs 450/-`. Handle both Indian (lakh) and Western digit grouping.
- **Dates:** `12-03-25`, `12-Mar-2025`, `12/03/2025`, `12MAR25`. Resolve two-digit years explicitly and document the rule.
- **Transaction types:** UPI (VPA, UPI Ref No.), IMPS, NEFT, RTGS, ATM, POS, NACH/ECS/standing instruction, EMI, cheque, FASTag, credit card spend, payment, and refund, failed or reversed transactions.
- **Account hints:** `A/c XX1234`, `Card ending 1234`, `a/c *1234`.
- **Sender IDs:** The Indian format is `XX-BANKID` (for example `VM-HDFCBK`). The prefix varies by operator and region, so match on the suffix. **Never guess sender IDs or message formats. Every template and sender needs a redacted real sample, or must be marked `needs-real-sample`.**
- **Special handling:**
  - OTP and promo messages are dropped and never stored.
  - Balance-only alerts update the account balance and create no transaction.
  - Credit-card bill payments are **not expenses**. A8 links them to the card's spend.
  - Mandate and subscription messages feed recurring detection.
  - Failed or declined transactions create no ledger entry.

## 6. Architecture

```
SMS Inbox ─► Ingestion ─► Filter ─► Parser Engine ─► Normalizer ─► Categorizer
                                        │                              │
                              (unparsed / low confidence)              ▼
                                        ▼                  Dedup & Transfer Matcher
                              NEEDS ATTENTION QUEUE ◄──────────────────┤
                                        │ (user resolves → creates rule)│
                                        └──────────────► Encrypted Ledger DB
                                                              │
                     Budgets · Goals · Reports · Backup / Export / Import ─► UI
Optional: Notification Listener ─► enrich + match with SMS transactions (A8)
```

**Pipeline stages for each message**
1. **Ingest:** one-time backfill of history, then a receiver for new SMS.
2. **Filter:** drop OTP, promo, and personal messages in memory. Nothing is persisted for dropped messages.
3. **Parse:** match sender and template, then extract amount, direction, account tail, merchant, date, balance, and reference ID.
4. **Normalize:** clean the merchant name, normalize currency, date, and number formats.
5. **Categorize:** user rules, then merchant dictionary, then keyword heuristics, then optional on-device ML.
6. **Reconcile:** merge duplicates, link refunds and reversals, detect own-account transfers and card-bill payments.
7. **Route:** high confidence goes to the ledger. Everything else goes to Needs Attention with a reason code.

**Initial confidence thresholds** (configurable; A10 tunes them on the corpus): parse ≥ 0.90 and category ≥ 0.80 to auto-accept. Below that, the item goes to the queue.

**Tech defaults** (challenge through an RFC): Kotlin and Jetpack Compose, Kotlin Multiplatform for shared logic (parser, categorizer, domain), SQLite with SQLCipher, WorkManager, declarative YAML/JSON template packs, libsodium for backup crypto.

## 7. Needs Attention Queue (core differentiator)

| Reason code | Meaning |
|---|---|
| `UNPARSED_FINANCIAL` | Looks financial but no template matched |
| `UNKNOWN_SENDER` | Financial-looking message from an unrecognized sender |
| `LOW_PARSE_CONFIDENCE` | Template matched but some fields are uncertain |
| `UNKNOWN_MERCHANT` | Merchant not in dictionary or rules |
| `LOW_CATEGORY_CONFIDENCE` | Category guess is below threshold |
| `POSSIBLE_DUPLICATE` | May be the same transaction as another |
| `POSSIBLE_TRANSFER` | May be a move between the user's own accounts |
| `AMBIGUOUS_ACCOUNT` | Cannot tell which account |
| `ANOMALY` | Unusually large or unusual compared with history |

**Actions:** confirm, edit fields, set category, "always do this for this merchant" (creates a rule), mark as transfer, merge with another, ignore, or "new bank format" (opens the sample reporter).

**UX requirements:** badge count on Home, reachable in one tap, grouping by merchant and reason ("12 items from XYZ Store"), swipe and bulk actions, undo for every action, optional daily digest. Every resolution feeds the learning loop.

**Sample reporter:** a one-tap tool that redacts account numbers, names, phone numbers, UPI IDs, and OTPs from a message and produces a shareable snippet for parser improvement requests. The user previews the redacted text before sharing.

## 8. Data Model (Contract v1)

```
Account       { id, name, type[bank|card|wallet|cash], institution, last4, currency, openingBalanceMinor, archived }
Transaction   { id, accountId, direction[debit|credit], amountMinor, currency, occurredAt, occurredTz,
                merchantId?, rawMerchant?, categoryId?, note?, balanceAfterMinor?, refId?,
                status[confirmed|pending_review|ignored], source[sms|notification|manual|import],
                sourceMessageId?, templateId?, importBatchId?, confidence{parse,category},
                explanation, linkedTxId?, isTransfer, tags[] }
SourceMessage { id, sender, receivedAt, bodyRedacted, bodyEncrypted?, hash, processedAt }
Merchant      { id, canonicalName, aliases[], defaultCategoryId? }
Category      { id, name, parentId?, icon, kind[expense|income|transfer] }
Rule          { id, matchers[{field,op,value}], action{setCategory|setMerchant|markTransfer|ignore}, priority, createdFrom[user|auto] }
Budget        { id, categoryId, period, amountMinor, rollover }
Goal          { id, name, targetMinor, savedMinor, deadline?, linkedAccountId? }
ReviewItem    { id, txId?|messageId, reasonCode, suggestedFix?, createdAt, resolvedAt?, resolution? }
ImportBatch   { id, source, profileId?, createdAt, counts, undoneAt? }
TemplatePack  { id, version, country, institution, senders[], templates[] }
```

**Rules**
- Money is **integer paise** (minor units), never floating point.
- Timestamps are stored in UTC, with the original timezone kept. The UI shows IST by default.
- IDs are UUIDs, stable across backup and restore.
- Default categories fit Indian life: Groceries, Dining, Fuel, Rent, Utilities (electricity, gas, water), Mobile/DTH/Internet, EMI/Loan, Insurance, Medical, Education, Travel, Shopping, Subscriptions, Investments (SIP, stocks), Donations, Cash Withdrawal, Salary, Refund, Transfer.

## 9. Template Packs

Banks are supported through declarative packs, not hard-coded logic, so contributors add banks without touching app code.

```yaml
id: example-bank-upi-debit-v1
status: synthetic-example          # real packs: verified | needs-real-sample
senders: ["*EXBANK"]               # suffix match
direction: debit
pattern: "(?i)Rs\\.?\\s?(?<amount>[\\d,]+\\.?\\d*) debited.*?A/c\\s?\\w*?(?<acct>\\d{4}).*?(?:to|VPA)\\s(?<merchant>\\S+).*?UPI Ref\\s?(?<ref>\\d+)"
tests:
  - input: "Rs.450.00 debited from A/c XX1234 to VPA shop@upi. UPI Ref 123456789012"
    expect: { amount: 45000, direction: debit, acct: "1234", merchant: "shop@upi", ref: "123456789012" }
```

- Every template ships with tests. A pack that fails its own tests cannot merge.
- Packs are **untrusted input**. They contain no code. The regex engine must be safe against catastrophic backtracking (linear-time engine or hard timeouts).
- All sample messages in the repo are synthetic or fully redacted.

## 10. Backup, Restore, Export, Import (summary)

The full spec is in [formats/ftbk-spec.md](formats/ftbk-spec.md).

- **`.ftbk`:** a readable `manifest.json` plus an encrypted payload (Argon2id-derived key wrapping a random data key; XChaCha20-Poly1305 streaming encryption), NDJSON data files, and checksums.
- **New phone:** install, choose "Restore from file," pick the file, enter the passphrase (or recovery key), preview, and restore atomically. After restore, SMS backfill skips anything already in the ledger, so nothing is double counted.
- **Exports:** `.ftbk`, JSON, CSV, XLSX, PDF, OFX/QIF, Firefly III CSV.
- **Imports:** CSV/Excel through a column-mapping wizard, OFX/QIF, and statement templates. Each import has a dry run and can be undone as a batch.
- **Auto backup:** weekly to a user-chosen folder through the system file picker, verified after writing.
- **`fintrack-cli`:** a PC tool that decrypts, validates, and converts backups, so users never depend on the app alone.
- None of this uses a network permission.

## 11. Modules and Agents

| ID | Agent | Owns | Core deliverables |
|---|---|---|---|
| A0 | Architect / Orchestrator | `/docs` (except owned subfolders), `/contracts` | Contracts, ADRs, roadmap, merges, arbitration |
| A1 | SMS Ingestion | `/modules/ingestion` | Permissions, backfill, receiver, financial filter, OTP drop |
| A2 | Parser Engine | `/modules/parser`, `/template-packs` | Matcher, extraction, confidence, India packs |
| A3 | Categorization | `/modules/categorizer` | Merchant cleanup, Indian merchant dictionary, rules engine |
| A4 | Review Queue | `/modules/review` | Queue, learning loop, sample reporter |
| A5 | Data and Storage | `/modules/data`, `/tools/fintrack-cli` | Encrypted DB, migrations, `.ftbk`, exports, backups, CLI |
| A6 | App Shell and UX | `/app`, `/design-system` | Screens, onboarding, restore wizard, themes |
| A7 | Money Features | `/modules/budget`, `/modules/goals`, `/modules/reports` | Budgets, goals, recurring detection, charts, PDF report |
| A8 | Reconciliation | `/modules/reconcile` | Dedup, refunds, transfers, card-bill payments, SMS and notification matching |
| A9 | Security and Privacy | `/modules/security`, `/docs/privacy` | Threat model, crypto review, DPDP notice, redaction library |
| A10 | QA | `/tests`, `/test-corpus`, `/.github` | Synthetic corpus, golden tests, CI, version fixtures |
| A11 | Accessibility, i18n, Docs | `/locales`, `/docs/guides`, `/docs/formats` (prose) | English and Hindi, accessibility audits, guides |
| A12 | Imports and Alternative Inputs | `/modules/import` | CSV/OFX import, notification listener, statement PDFs |

**Acceptance criteria**
- **A1:** 10,000 messages backfilled in under 60 s on a mid-range device. New SMS processed within 5 s. Non-financial content never persisted.
- **A2:** At least 95% field accuracy on the corpus for supported banks. Unknown formats never silently mis-parsed; they emit `UNPARSED_FINANCIAL`.
- **A3:** At least 85% top-1 category accuracy on the corpus. Every result has an explanation string.
- **A4:** One resolution can auto-resolve similar items. Undo works for every action.
- **A5:** Round-trip restore is lossless, atomic, and idempotent. 100,000 transactions back up and restore in under 60 s. DB encrypted at rest.
- **A6:** Meets WCAG 2.2 AA. The queue is one tap from Home.
- **A7:** Monthly needed = (target − saved) ÷ months left, implemented exactly. Budgets update in real time.
- **A8:** No double counting of SMS and notification pairs. Card-bill payments are not counted as expenses.
- **A9:** Threat model published and current. No INTERNET permission. Redaction tested against a PII corpus.
- **A10:** CI gates every PR. A fixture backup exists for every released schema version.
- **A11:** All user-facing strings are localized in English and Hindi. Accessibility audit completed each milestone.
- **A12:** Import dry run is accurate. Every import is undoable. Imported duplicates are caught.

## 12. Contracts

Contracts live in `/contracts` and are owned by A0.

```kotlin
interface MessageSource    { fun backfill(since: Instant?): Flow<RawSms>; fun incoming(): Flow<RawSms> }
interface MessageFilter    { fun classify(sms: RawSms): FilterResult }   // FINANCIAL|OTP|PROMO|PERSONAL|UNKNOWN
interface Parser           { fun parse(sms: RawSms): ParseResult }       // Parsed(fields, confidence, templateId) | Unparsed(reason)
interface Categorizer      { fun categorize(p: ParsedTx): CategoryResult }
interface Reconciler       { fun reconcile(tx: Tx, existing: List<Tx>): ReconcileResult }
interface ReviewQueue      { fun enqueue(i: ReviewItem); fun observe(): Flow<List<ReviewItem>>
                             fun resolve(id: Id, r: Resolution, createRule: Boolean) }
interface BackupService    { fun createBackup(opts: BackupOptions): Flow<Progress>
                             fun restore(file: Uri, cred: Credential, mode: RestoreMode): Flow<Progress> }
interface ImportService    { fun dryRun(src: ImportSource, profile: MappingProfile): ImportPreview
                             fun commit(preview: ImportPreview): BatchId; fun undo(batch: BatchId) }
interface ExportService    { fun export(fmt: ExportFormat, opts: ExportOptions): Flow<Progress> }
interface LedgerRepository { /* A5 */ }
interface RuleEngine       { /* A3 executes, A5 stores */ }
```

Contract changes require an RFC. Breaking changes bump the contract version, and A0 coordinates the migration.

## 13. Coordination

See [CONTRIBUTING.md](../CONTRIBUTING.md) for the full process. In summary:
- One owner per folder (see `CODEOWNERS`). Others propose changes by PR or issue.
- Contract first, with fakes until the real module lands.
- Small PRs on branches `agent/<ID>/<slug>`. Never push to `main`.
- Claim tasks in `/tasks/<ID>.md` before starting.
- Share ideas as RFCs in `/docs/rfcs`. A0 decides. Accepted RFCs become ADRs in `/docs/adr`.
- Append to `/docs/STATUS.md` after each work session.
- Conflicts: the module owner decides internals, A0 decides cross-module questions, the human owner decides product direction.

## 14. Quality Gates (CI)

Build, unit tests, template-pack tests, corpus accuracy regression (must not drop), schema and migration tests, backup round-trip and version-fixture tests, lint, dependency vulnerability scan, accessibility lint, **INTERNET-permission block**, new-permission review check, log scan for plaintext financial data, and a PII scan of `/test-corpus`.

## 15. Roadmap (8 weeks to beta)

| Milestone | Focus |
|---|---|
| **M0 (week 1)** | A0 repo, contracts, CODEOWNERS. A10 CI skeleton. A5 schema draft. A6 design system. A9 threat model |
| **M1 (weeks 2-3)** | A1 ingestion and filter. A2 parser and P1 packs. A5 DB and repositories. A6 ledger screens on fakes. A10 corpus v1 |
| **M2 (weeks 4-5)** | A3 categorizer. A4 queue. A8 dedup. A5 `.ftbk` backup and restore. A11 Hindi and accessibility audit 1 |
| **M3 (weeks 6-7)** | A7 budgets and goals. A5 exports. A12 CSV import. A9 security review. A10 performance tests |
| **M4 (week 8)** | Bug bash, docs, Play-first beta with Permissions Declaration; F-Droid/direct APK fallback prepared if rejected |
| **v0.5+** | P2 packs, notification listener, recurring detection, OFX, statement PDFs, iOS feasibility RFC |

Durations are estimates and depend on how many agents run in parallel.

## 16. Risks

| Risk | Mitigation |
|---|---|
| Play Store rejects SMS permission | Fall back to F-Droid and direct APK; keep notification and import fallbacks; document the rejection and resubmit declaration only with owner approval |
| Bank SMS formats change | Declarative packs, community contributions, sample reporter |
| Wrong amounts erode trust | Confidence thresholds, Needs Attention, explanations everywhere |
| Lost backup passphrase | Warnings, optional recovery key, test-restore prompt after first backup |
| Real SMS samples leak personal data | Redaction tool, synthetic-only corpus, CI PII scan |
| Wallet and UPI apps lack SMS | Bank SMS as source of truth, optional notification listener |
| Spoofed or fake bank SMS | Sender checks, confidence scoring, unknown senders go to review |
| Malicious template packs or backup files | Packs are data only with a safe regex engine, strict import validation |
| Agents conflict or duplicate work | CODEOWNERS, contracts, task claiming, A0 arbitration |
| Scope creep | MVP boundary and RFCs for additions |

## 17. Open Items for the Owner

1. Collect 20-30 **redacted real SMS samples per institution** and add them to `/test-corpus` (the single most valuable contribution).
2. Confirm or change any default in §2.
3. Create the GitHub repository and replace placeholders in `CODEOWNERS`.
4. Arrange a legal review of the privacy notice before public launch.

## 18. Glossary

- **Paise / minor units:** 1 rupee = 100 paise. All amounts are stored as integer paise.
- **VPA:** UPI Virtual Payment Address, such as `name@bank`.
- **Template pack:** a data file describing how to parse one institution's messages.
- **Needs Attention:** the queue of items the app could not resolve confidently.
- **`.ftbk`:** the FinTrack backup file format.
- **RFC / ADR:** a proposal document / a recorded decision.
