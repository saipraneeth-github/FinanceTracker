# JSON Schemas (A0-003)

One schema per data-model record in `/contracts/src/commonMain/kotlin/fintrack/contracts/Models.kt`
plus the `.ftbk` manifest (`docs/formats/ftbk-spec.md` §4) and the review item. Used by:

- `.ftbk` reader validation (A5) — every NDJSON record is validated
- Import (A12) and CI (A10)
- `tools/validate.py` (local + CI gate)

## On-disk conventions (the app MUST follow these when serializing)

- Field names match the Kotlin data-class properties as-is (camelCase).
- Money fields end in `Minor` and are **integer** minor units (paise for INR). Never floats.
- Timestamps are ISO 8601 UTC strings (`2025-06-01T09:30:00Z`). Original timezone in `occurredTz` (IANA name).
- **Enums are snake_case lowercase on disk** (`debit`, `confirmed`, `pending_review`), even though the
  Kotlin enum constants are UPPER_SNAKE. Kotlin models MUST use `@SerialName` when serialization is wired
  to match these values exactly.
- `reasonCode` is the exception: it is stored as the UPPER_SNAKE enum name (see `review_item.schema.json`).
- Unknown fields are allowed (`additionalProperties: true`) everywhere and MUST be preserved
  (`_extra` on round trip) per ftbk-spec §6.1.
- `resolution` in `review_item` is a discriminated union on `type`
  (`confirm | edit | set_category | mark_transfer | merge | ignore`); tighten to a `oneOf` when the
  Kotlin model is finalized (A4 owns).

| Schema | Record | Kotlin source |
|---|---|---|
| account.schema.json | Account | Models.kt |
| transaction.schema.json | Transaction | Models.kt |
| source_message.schema.json | SourceMessage | Models.kt |
| merchant.schema.json | Merchant | Models.kt |
| category.schema.json | Category | Models.kt |
| rule.schema.json | Rule (+ Matcher, RuleAction) | Models.kt |
| budget.schema.json | Budget | Models.kt |
| goal.schema.json | Goal | Models.kt |
| review_item.schema.json | ReviewItem | Review.kt |
| import_batch.schema.json | ImportBatch | Models.kt |
| template_pack.schema.json | TemplatePack | Models.kt |
| manifest.schema.json | `.ftbk` manifest | ftbk-spec §4 |

A0-003 remaining: round-trip check against a Kotlin serializer once serialization is added to the models.
