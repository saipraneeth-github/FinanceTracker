# FinTrack Backup Format (`.ftbk`) Specification

- Format name: `fintrack-backup`
- Format version: **1** (draft)
- Owners: A5 (implementation), A9 (cryptography review), A11 (documentation)
- Keywords: MUST, SHOULD, and MAY follow RFC 2119.

## 1. Purpose

A single file that contains a complete FinTrack data set so the user can:
1. Move to a new phone using only this file and a passphrase or recovery key.
2. Keep safe copies in any folder, including cloud-synced folders, without trusting the storage provider.
3. Read their data without the app, using the open `fintrack-cli` tool and this specification.

## 2. Design Goals

- **Confidential:** payload is encrypted. Only the passphrase or recovery key can open it.
- **Tamper-evident:** any modification or truncation is detected.
- **Streamable:** 100,000+ transactions are processed with bounded memory.
- **Forward-compatible:** older files restore in newer apps. Unknown fields survive round trips.
- **Safe to parse:** the reader treats the file as untrusted input.
- **No server, no network.**

## 3. Container

A `.ftbk` file is a standard ZIP archive (entries **stored**, not compressed, because the payload is already compressed and encrypted) containing exactly:

| Entry | Content |
|---|---|
| `manifest.json` | UTF-8 JSON. Readable without any secret. Contains no financial data. |
| `payload.enc` | The encrypted inner archive (when `encryption.mode` is `keyed`). |
| `payload.zip` | The inner archive in plaintext (only when `encryption.mode` is `none`; see §11). |

Readers MUST reject archives with other entries, entry names containing `/`, `\`, or `..`, absolute paths, or duplicate names.

Recommended file name: `fintrack-YYYY-MM-DD.ftbk`. Plaintext backups MUST use `fintrack-YYYY-MM-DD-UNENCRYPTED.ftbk`.

MIME type: `application/vnd.fintrack.backup+zip` (provisional).

## 4. Manifest

```json
{
  "format": "fintrack-backup",
  "formatVersion": 1,
  "schemaVersion": 7,
  "appVersion": "0.4.2",
  "createdAt": "2025-06-01T09:30:00Z",
  "deviceLabel": "Pixel 6",
  "encryption": {
    "mode": "keyed",
    "cipher": "xchacha20poly1305-secretstream",
    "chunkSize": 65536,
    "streamHeader": "<base64, 24 bytes>",
    "keyWraps": [
      {
        "type": "passphrase",
        "kdf": "argon2id",
        "kdfParams": { "memoryKiB": 65536, "iterations": 3, "parallelism": 2 },
        "salt": "<base64, 16 bytes>",
        "nonce": "<base64, 24 bytes>",
        "wrappedKey": "<base64>"
      },
      {
        "type": "recovery",
        "scheme": "x25519-sealedbox",
        "recipientKeyId": "<hex, first 8 bytes of SHA-256 of the public key>",
        "wrappedKey": "<base64>"
      }
    ]
  },
  "counts": { "accounts": 5, "transactions": 12840, "rules": 63 },
  "includesRawMessages": false,
  "payloadSha256": "<hex, SHA-256 of the payload entry bytes>"
}
```

| Field | Rules |
|---|---|
| `format` | MUST equal `fintrack-backup`. |
| `formatVersion` | Integer. Readers MUST refuse versions higher than they support (`FTBK_UNSUPPORTED_VERSION`). |
| `schemaVersion` | Integer version of the app's database schema. Readers migrate older schemas forward. Readers MUST refuse newer ones (`FTBK_SCHEMA_TOO_NEW`) and tell the user to update the app. |
| `appVersion`, `deviceLabel` | Informational only. `deviceLabel` is user-editable and MAY be omitted. |
| `createdAt` | ISO 8601 UTC. |
| `encryption.mode` | `keyed` or `none`. |
| `keyWraps` | At least one wrap. A `passphrase` wrap is required. A `recovery` wrap is optional. |
| `counts` | Informational. **Unauthenticated until the payload is decrypted and verified.** The UI shows them as "unverified" before unlock. |
| `includesRawMessages` | `true` only if the user opted in to raw SMS text. |
| `payloadSha256` | Lets a reader detect a damaged file before spending time on key derivation. |

Unknown manifest fields MUST be ignored. Manifest size MUST NOT exceed 64 KiB.

## 5. Cryptography

All primitives come from **libsodium** (or an equivalent audited library). No custom constructions.

### 5.1 Key hierarchy

```
passphrase ──Argon2id──► KEK_p ──wraps──┐
                                        ├──► DEK (random 256-bit) ──► encrypts payload
recovery seed ──X25519 sealed box───────┘
```

- **DEK** (data encryption key): 32 random bytes generated for each backup.
- **Passphrase wrap:** `KEK_p = Argon2id(passphrase, salt, params)` (32 bytes). `wrappedKey = XChaCha20-Poly1305(KEK_p, nonce, DEK, AAD)`.
- **Recovery wrap (optional):** the recovery key is a 32-byte seed that deterministically produces an X25519 key pair. The app stores **only the public key**. Each backup wraps the DEK to that public key with `crypto_box_seal`. This means the same printed recovery key opens every backup, and the app never stores the secret.
- **AAD** (associated data) for the passphrase wrap is the UTF-8 string `fintrack-ftbk-v1|<formatVersion>|<schemaVersion>|<createdAt>|<streamHeader>`. This binds the wrap to the file.

### 5.2 Passphrase KDF

- Algorithm: **Argon2id**. Default parameters: 64 MiB memory, 3 iterations, parallelism 2 (targeting about 1 s on a mid-range phone). Writers MAY increase them.
- Readers MUST enforce bounds before deriving a key: memory between 8 MiB and 1 GiB, iterations between 1 and 10, parallelism between 1 and 8. Out-of-range values return `FTBK_LIMIT_EXCEEDED`. This stops a hostile manifest from exhausting memory.
- Salt: 16 random bytes.
- Passphrases are normalized to Unicode NFKC before use.

### 5.3 Recovery key

- 32 random bytes of entropy, shown to the user **once** as **24 words** from the BIP-39 English word list (264 bits including the 8-bit checksum).
- The checksum lets the app detect typos before attempting to decrypt.
- Key pair: `crypto_box_seed_keypair(seed)`.
- The UI MUST warn that anyone with the 24 words can open every backup, and that the words cannot be recovered if lost.

### 5.4 Payload encryption

- `payload.enc` is the inner ZIP (§6) encrypted with **`crypto_secretstream_xchacha20poly1305`** under the DEK, in chunks of `chunkSize` bytes (default 64 KiB).
- Every chunk is authenticated. The stream's final tag is required, so **truncation is detected**.
- `streamHeader` (the secretstream header) is stored in the manifest and also in the first bytes of `payload.enc`. A reader MUST check that both are identical.

### 5.5 What this does not protect

- Metadata in the manifest (version, date, counts, device label) is visible.
- A weak passphrase can be brute-forced offline. The UI MUST show a strength meter and recommend at least 12 characters or a passphrase of several random words.
- The `counts` values are not authenticated before decryption (see §4).

## 6. Inner Archive

After decryption, the inner archive is a ZIP (deflate allowed) with this layout. Entry names are an **allowlist**. Readers MUST reject unknown top-level names except under `extensions/`.

```
accounts.ndjson
transactions.ndjson
categories.ndjson
merchants.ndjson
rules.ndjson
budgets.ndjson
goals.ndjson
review_items.ndjson
source_messages.ndjson      (redacted bodies; raw bodies only if includesRawMessages)
import_batches.ndjson
template_packs/<packId>.json   (only user-added or edited packs)
settings.json
checksums.sha256
extensions/...               (optional, ignored by older readers)
```

### 6.1 NDJSON rules

- One JSON object per line, UTF-8, `\n` line endings, no trailing commas, maximum line length 1 MiB.
- Each record contains its `id` (UUID). Field names follow the data model in `docs/PLAN.md` §8.
- **Money** is an integer number of minor units in fields ending in `Minor` (for example `amountMinor: 45000` means ₹450.00). Never floats. The currency is in the `currency` field (ISO 4217).
- **Timestamps** are ISO 8601 UTC strings. Original timezone is kept in `occurredTz` (IANA name).
- **Unknown fields** MUST be preserved. Importers store them in an `_extra` map and exporters write them back.
- Records may be in any order. References (`accountId`, `merchantId`, `linkedTxId`) are resolved after all files are read.

### 6.2 `checksums.sha256`

Lines of `<hex-sha256>  <entry-name>` (two spaces) for every data entry. The reader verifies every listed entry (`FTBK_CHECKSUM_MISMATCH` on failure).

### 6.3 `settings.json`

User settings, learned preferences, and thresholds. It MUST NOT contain the passphrase, any derived key, or any Keystore material.

## 7. Writing a Backup (procedure)

1. Snapshot the database in a read transaction so the export is consistent.
2. Stream each table to its NDJSON entry, computing SHA-256 as you write. Memory use must stay bounded.
3. Write `checksums.sha256`, then close the inner ZIP.
4. Generate a random DEK. Build the key wraps (passphrase, and recovery if enabled).
5. Encrypt the inner ZIP into `payload.enc` through secretstream, and compute `payloadSha256`.
6. Write the manifest, then assemble the outer ZIP into a **temporary file** next to the destination.
7. **Verify:** reopen the temporary file, check `payloadSha256`, unwrap the DEK, decrypt, and verify every checksum and the record counts.
8. Only then move the temporary file to the final name. On any failure, delete the temporary file and show an error. Never leave a partial backup under a final name.
9. Apply retention (default keep the last 4 automatic backups) **only after** the new backup has verified successfully.

## 8. Reading a Backup (procedure)

1. Open the ZIP and validate the entry allowlist and sizes.
2. Parse the manifest and check `format`, `formatVersion`, and `schemaVersion`. Show a summary (date, device label, unverified counts, version).
3. Verify `payloadSha256`.
4. Ask for the passphrase or recovery key. Derive the KEK (with the §5.2 bounds) and unwrap the DEK. If this fails, return `FTBK_WRONG_CREDENTIAL`. This also covers a tampered manifest, and the message MUST NOT say which.
5. Decrypt the stream to a temporary location, or stream it directly into the inner ZIP reader. Enforce a maximum decompressed size and compression ratio (default: 4 GiB total, ratio 100:1) to defeat zip bombs (`FTBK_LIMIT_EXCEEDED`).
6. Verify `checksums.sha256` for every entry. Validate every record against the JSON Schemas in `/contracts/schemas/`.
7. Show a preview (accounts, date range, verified counts) and let the user choose a restore mode (§9).
8. Delete temporary decrypted data when finished, including on failure.

## 9. Restore Semantics

- **Atomic:** the whole restore runs in one database transaction. If anything fails or the app is killed, the previous data remains untouched.
- **Replace mode:** after successful validation, the current data set is replaced.
- **Merge mode:** records are matched first by `id`, then by (account, `refId`, `amountMinor`, `occurredAt`). **Importing the same file twice MUST change nothing** (idempotent). Conflicts follow "newest `updatedAt` wins" and are listed in a report.
- **Migration:** a backup with an older `schemaVersion` is migrated forward in memory before it is written.
- **No double counting after restore:** `source_messages` hashes and transaction `refId`s are restored, so the new phone's SMS backfill skips messages that are already in the ledger.
- **Settings and rules are restored,** so the Needs Attention queue does not start from zero.
- **Keys are never restored from the file.** The new phone creates a new local database key (SQLCipher key protected by the Keystore), and the restored data is re-encrypted under it.

## 10. Compatibility and Versioning

- `formatVersion` changes only for incompatible container or crypto changes. Adding optional fields or files does **not** change it.
- `schemaVersion` follows the app's database migrations. **Old migrations are never edited.**
- CI keeps a **fixture backup for every released `schemaVersion`** and restores each one with the latest code.
- Files written by newer apps with a higher `schemaVersion` are refused with a clear "please update the app" message, never guessed.
- Deprecations are announced in an ADR at least one release in advance.

## 11. Unencrypted Mode (`mode: none`)

- Off by default. The user must confirm a warning: "This file contains your financial history and is NOT protected. Anyone who gets it can read it."
- The payload entry is `payload.zip`. There are no `keyWraps`. The file name carries `UNENCRYPTED`.
- Integrity checks (`payloadSha256`, `checksums.sha256`) still apply, but they do not stop deliberate tampering.

## 12. Error Codes

| Code | Meaning | User-facing guidance |
|---|---|---|
| `FTBK_NOT_A_BACKUP` | Not a valid `.ftbk` container | "This isn't a FinTrack backup file." |
| `FTBK_UNSUPPORTED_VERSION` | `formatVersion` newer than supported | "Update FinTrack to open this file." |
| `FTBK_SCHEMA_TOO_NEW` | `schemaVersion` newer than the app | "This backup is from a newer version. Update the app." |
| `FTBK_WRONG_CREDENTIAL` | Passphrase or recovery key rejected (or manifest tampered) | "That passphrase didn't work." Add a delay between attempts. |
| `FTBK_CORRUPT` | Structure or record validation failed | "The file is damaged." |
| `FTBK_TRUNCATED` | Stream ended early | "The file is incomplete. Try the copy again." |
| `FTBK_CHECKSUM_MISMATCH` | Hash check failed | "The file was changed or damaged." |
| `FTBK_LIMIT_EXCEEDED` | KDF bounds, size, or ratio limit hit | "The file looks unsafe and was not opened." |

Error messages MUST NOT include any decrypted content.

## 13. Reference CLI (`fintrack-cli`)

Lives in `/tools/fintrack-cli` (owner A5). Minimum commands:

```
fintrack-cli inspect  <file.ftbk>                       # prints the manifest (no secret needed)
fintrack-cli verify   <file.ftbk> [--recovery-key ...]  # decrypts and verifies checksums
fintrack-cli extract  <file.ftbk> --out <dir>           # writes the NDJSON files
fintrack-cli convert  <file.ftbk> --to csv|json|ofx     # converts
```

The passphrase is read from an interactive prompt or a file descriptor, never from a command-line argument (to keep it out of shell history).

## 14. Security Requirements (summary; see the threat model)

- The reader treats every byte as untrusted: allowlist entries, bounded sizes, safe path handling, KDF bounds, and ratio limits.
- Fuzz tests (A10) cover the container, manifest, stream, and NDJSON readers.
- Passphrases and keys are never logged and are zeroed from memory when practical.
- A9 reviews any change to §5.

## 15. Conformance Tests (A10 and A5)

1. **Round trip:** export, restore on a clean install, and compare all counts, amounts, links, rules, and settings.
2. **Cross-version:** every released `schemaVersion` fixture restores correctly.
3. **Scale:** 100,000 transactions back up and restore in under 60 s on a mid-range device without running out of memory.
4. **Interruption:** killing the app mid-backup or mid-restore leaves previous data and files intact.
5. **Idempotence:** restoring the same file twice in merge mode creates zero duplicates.
6. **Tamper:** flipping a byte in any region, truncating, and swapping the manifest are all rejected with no partial import.
7. **Wrong credential:** rejected without crashing or leaking information.
8. **Recovery key:** opens backups created before and after a passphrase change.
9. **Hostile files:** zip bombs, path traversal, oversized KDF parameters, and malformed NDJSON are rejected safely.
10. **CLI parity:** `fintrack-cli` reads every file the app writes.
11. **No network:** no network calls during backup or restore. CI confirms the INTERNET permission is absent.

## 16. Open Questions

- Should the manifest include a keyed MAC so that `counts` is authenticated before unlock? (Proposed for a later RFC.)
- Should large `source_messages` be split into multiple entries for faster partial restores?
- Should the format support differential (incremental) backups in the future?

## 17. Version History

| formatVersion | Date | Notes |
|---|---|---|
| 1 | draft | Initial specification |
