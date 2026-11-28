# JSON Schemas (A0-003, starter)

One schema per data-model record, generated from `/contracts/*.kt`. Used by:
- `.ftbk` reader validation (A5) — every NDJSON record is validated
- Import (A12) and CI (A10)

Starter present: `transaction.schema.json`. A0-003 to add: `account`, `source_message`,
`merchant`, `category`, `rule`, `budget`, `goal`, `review_item`, `import_batch`, `manifest`,
`template_pack`. Unknown fields are allowed (`additionalProperties: true`) and MUST be
preserved via `_extra` on round trip (see ftbk-spec §6.1).
