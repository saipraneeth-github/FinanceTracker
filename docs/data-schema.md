# FinTrack Data Schema v1 (A5-001)

Draft physical schema for the SQLCipher database. Implemented as constants in
`modules/data/src/commonMain/kotlin/fintrack/data/DatabaseSchema.kt`; SQLCipher wiring is A5-002.

## Conventions

- Money is **integer minor units** in `*_minor` columns (paise for INR). No floats/doubles.
- Timestamps are ISO-8601 UTC strings; the original IANA timezone is kept in `occurred_tz`.
- IDs are UUID strings, stable across backup and restore.
- Enum-like values are snake_case on disk (`debit`, `pending_review`) matching `/contracts/schemas`;
  `review_items.reason_code` keeps the UPPER_SNAKE contract value.
- JSON payload columns are used for list/union structures (`tags_json`, `matchers_json`,
  `resolution_json`, `*_json`) and must round-trip unknown fields via `extra_json` (`.ftbk` spec §6.1).
- `confidence_parse` / `confidence_category` are the *only* REAL columns and are bounded to `[0, 1]`;
  they are never used for money.
- Foreign keys use `ON UPDATE CASCADE` and explicit `ON DELETE` behavior. Old migrations are never edited;
  schema changes arrive only as new migrations (A5-004).

## Tables

| Table | Contract record | Notes |
|---|---|---|
| `schema_meta` | — | Single-row style migration marker; `SCHEMA_VERSION = 1`. |
| `settings` | Settings | App settings and learned preferences; no keys or passphrase material (`.ftbk` §6.3). |
| `accounts` | Account | `opening_balance_minor` integer paise. |
| `source_messages` | SourceMessage | `hash` unique; only redacted bodies stored by default; raw only opt-in and encrypted. OTPs/promos/personal are never stored. |
| `merchants` | Merchant | Aliases in `aliases_json`. |
| `categories` | Category | Defaults are seeded from `contracts.DefaultCategories` (A0-005). |
| `rules` | Rule | `matchers_json` / `action_json`; deterministic priority ordering (A3). |
| `transactions` | Transaction | Core ledger. `ref_id` indexed for backup/restore and duplicate detection. |
| `budgets` | Budget | Unique `(category_id, period)`, `period` = `YYYY-MM`. |
| `goals` | Goal | `deadline` nullable ISO-8601. |
| `review_items` | ReviewItem | One of `tx_id` / `message_id` required. |
| `import_batches` | ImportBatch | Undo metadata for imports (A12). |
| `template_packs` | TemplatePack | Only user-added/edited packs are stored (`.ftbk` §6). |

## Not in v1 / open items

- SQLCipher integration, Keystore wrapping, and `allowBackup=false` verification are A5-002.
- Migration runner and fixture backups are A5-004 / A10-006.
- Category/tag seeding from contracts is A5-003; this draft defines shape only.
- Merging `source_messages.hash` with transaction `ref_id` restoration remains the no-double-counting mechanism (`.ftbk` §9).
