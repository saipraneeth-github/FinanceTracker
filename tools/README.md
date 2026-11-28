# Tools

- `validate.py` — repo validator (A10-004 + A0-003): PII scan (Aadhaar/PAN/Indian mobile/card/email), JSON Schema + corpus NDJSON validation, template-pack lint. No network. Requires `pip install jsonschema PyYAML`.
- `check_no_internet.py` — fails if any Android manifest declares INTERNET/network permissions (P1 privacy gate).
- `fintrack-cli/` — future PC tool to inspect/verify/convert `.ftbk` backups (A5). See its README and `docs/formats/ftbk-spec.md` §13.
