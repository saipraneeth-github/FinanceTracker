# Google Play SMS Permissions Declaration (DRAFT — do not submit)

> **Status: Draft 2026-11-28.** Product direction set by the owner: **Google Play is the primary channel** (PLAN §4, threat model C4). This document is an engineering draft for the Play Console “Permissions Declaration Form” for restricted SMS permissions. It is not legal advice, not Play approval, and must be reviewed by A9 and counsel before submission. **Legal review of the privacy notice/DPDP statements is still pending and remains a launch blocker.** If Play rejects the declaration, fall back to F-Droid/direct APK rather than weakening controls.

## App summary

- App name: FinTrack
- Package name: `in.fintrack.app`
- Store listing category: Finance
- Permissions in scope: `android.permission.READ_SMS`, `android.permission.RECEIVE_SMS`
- Distribution: Google Play primary; F-Droid/direct APK fallback
- Network access: **None.** No INTERNET permission, no analytics, no ads, no server.

## Core functionality that requires SMS access

FinTrack exists to turn the user’s own bank and credit-card alert messages into an on-device ledger. Users spend significant manual effort copying amounts and dates from SMS into spreadsheets or finance apps; FinTrack automates that work **locally on the device**, categorizes with user-approved rules, and surfaces only ambiguous messages for review. The app is not useful as a general SMS client, but its primary purpose cannot be delivered without reading financial SMS on the device at the user’s explicit request.

Play Console’s declaration for restricted SMS/Call Log permissions generally requires that the permission is essential to the app’s core functionality. FinTrack’s position is:

- **Essentiality:** Without `READ_SMS`, historical bank transactions cannot be imported. Without `RECEIVE_SMS`, new transactions cannot be captured without manual entry. These are the app’s core functions.
- **User control:** Permissions are requested just-in-time after a plain-language explanation, not at install. The user can deny, revoke, and then delete all data at any time.
- **No secondary use:** SMS content is not sold, shared, used for advertising, credit scoring, profiling, training models, or analytics. There is no server to receive it.
- **Minimization:** OTPs, offers, and personal messages are never stored. Financial messages are parsed on-device; only transactions and user-opted-in redacted text persist.
- **Transparency:** Every parse shows an explanation and every low-confidence message lands in Needs Attention rather than silently guessing.
- **Deletion:** Settings → Delete all data removes the database, keys, caches, and schedules; the UI states that backup files saved elsewhere must be deleted separately.

## What the app does NOT do

- Not a default SMS replacement and not intended to be.
- No reading or storing OTP/promo/personal messages.
- No sending SMS; `SEND_SMS` is not requested.
- No internet, no cloud sync performed by the app, no advertising SDKs, no crash-reporting SDKs or analytics.
- No access to contacts, location, microphone, or camera.
- No claims of financial/tax/legal advice.

## Exact data handling

| Data | Stored? | Retention |
|---|---|---|
| Raw financial SMS | No (only while processing) | Until parse completes |
| Redacted financial SMS text | Only if user enables it | Until user deletes data |
| Parsed ledger (amount, date, merchant text, last 4 of account, ref id) | Yes, encrypted local DB | Until user deletes data |
| OTP / promo / personal SMS | **No** | Never persisted |
| Backups (`.ftbk`) | Only when user exports | User-controlled files; encrypted by default |

## Declaration bullets to adapt in Play Console

1. **Core functionality:** Finance management and tracking of the user’s own financial transactions from SMS.
2. **Why permissions are needed:** Parse user’s financial SMS to create transaction records; cannot be done with non-SMS APIs without manual entry.
3. **User benefit:** Automatic, private ledger; user reviews uncertain items; user can export or erase everything.
4. **Data safety:** No data leaves the device except user-initiated backups/exports; no network permission; no collection.
5. **Policy compliance:** No ads, no tracking SDKs, no sale of data, no credential collection (passwords, CVV, UPI PIN).
6. **Deletion path:** In-app Delete all data plus Play-requested data-deletion URL (owned and published before release).

## Risk assessment and fallback

Play may still reject a finance SMS permission declaration. If rejected:

1. Do **not** weaken privacy controls or add workaround collection.
2. Release through F-Droid and direct APK with the same declarations and checksums.
3. Consider optional v0.5 notification-listener enrichment/import-only workflows with separate consent and A9 review.
4. Re-apply for Play SMS permissions only after counsel/A9 review and an explicit owner decision.

## Submission checklist (owner + A9 + counsel)

- [ ] Legal review of privacy notice and DPDP Act statements signed off
- [ ] Data-deletion URL published and matches app behavior
- [ ] Store listing category/features match this document (no overclaim)
- [ ] Play Data Safety form matches threat model §4 and §6
- [ ] Signing key custody, SBOM, and release checklist ready (A0-009/A9-012)
- [ ] F-Droid/APK fallback release tested
