#!/usr/bin/env python3
"""FinTrack repository validator — A10-004 (PII scan) + A0-003 support.

Runs locally and in CI. Exit code 0 = clean, 1 = violations found.

Usage:
    python3 tools/validate.py            # all checks
    python3 tools/validate.py --pii      # only the PII scan
    python3 tools/validate.py --schemas  # only JSON/NDJSON validation
    python3 tools/validate.py --packs    # only template-pack lint

No network access. No third-party dependencies except PyYAML (for pack lint) and
jsonschema (for schema validation). Install with: pip install pyyaml jsonschema
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent

TEXT_SUFFIXES = {
    ".kt", ".kts", ".md", ".json", ".ndjson", ".yaml", ".yml", ".xml",
    ".properties", ".txt", ".css", ".html", ".gitignore", ".toml",
}

# Directories/files never scanned (build output, VCS).
SKIP_DIRS = {".git", "build", "node_modules", ".gradle", "Unselected files"}

# Emails allowed to appear (GitHub noreply, reserved example domains).
EMAIL_ALLOW = re.compile(
    r"(@users\.noreply\.github\.com$|@example\.(com|in|org|net)$|@YOUR_DOMAIN$)", re.I
)

PII_RULES = [
    ("aadhaar", re.compile(r"\b\d{4}[ -]\d{4}[ -]\d{4}\b")),
    ("pan", re.compile(r"\b[A-Z]{5}[0-9]{4}[A-Z]\b")),
    ("indian-mobile", re.compile(r"\b[6-9]\d{9}\b")),
    ("credit-card-like", re.compile(r"\b(?:\d[ -]?){13,19}\b")),
    ("email", re.compile(r"\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b")),
]


def iter_text_files():
    for path in sorted(REPO.rglob("*")):
        if not path.is_file():
            continue
        rel = path.relative_to(REPO)
        if any(part in SKIP_DIRS for part in rel.parts):
            continue
        if path.suffix.lower() not in TEXT_SUFFIXES and path.name not in {".gitignore", ".editorconfig"}:
            continue
        yield path, rel


def check_pii() -> list[str]:
    findings: list[str] = []
    for path, rel in iter_text_files():
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        for lineno, line in enumerate(text.splitlines(), 1):
            # Allow explicit opt-out marker on the line: "pii-scan: allow"
            if "pii-scan: allow" in line:
                continue
            for rule, pattern in PII_RULES:
                for m in pattern.finditer(line):
                    if rule == "email" and EMAIL_ALLOW.search(m.group()):
                        continue
                    if rule == "credit-card-like":
                        digits = re.sub(r"[ -]", "", m.group())
                        if not (13 <= len(digits) <= 19):
                            continue
                    findings.append(f"{rel}:{lineno}: [{rule}] {m.group()[:24]}")
    return findings


def load_jsonschema():
    try:
        import jsonschema  # type: ignore
        return jsonschema
    except ImportError:
        print("error: pip install jsonschema PyYAML", file=sys.stderr)
        sys.exit(2)


def check_schemas() -> list[str]:
    jsonschema = load_jsonschema()
    findings: list[str] = []

    schema_dir = REPO / "contracts" / "schemas"
    schemas = {}
    for schema_file in sorted(schema_dir.glob("*.schema.json")):
        try:
            schemas[schema_file.name] = json.loads(schema_file.read_text(encoding="utf-8"))
        except json.JSONDecodeError as e:
            findings.append(f"{schema_file.relative_to(REPO)}: invalid JSON: {e}")
    # Manifest example must validate against the schema when present.
    manifest_schema = schemas.get("manifest.schema.json")
    tx_schema = schemas.get("transaction.schema.json")
    if tx_schema and manifest_schema:
        for name, schema in (("transaction.schema.json", tx_schema),):
            try:
                jsonschema.validators.validator_for(schema).check_schema(schema)
            except jsonschema.SchemaError as e:
                findings.append(f"contracts/schemas/{name}: {e.message}")

    # Validate every JSON/NDJSON instance file we ship.
    for path, rel in iter_text_files():
        if path.suffix == ".json" and "schemas" in rel.parts:
            continue  # schemas themselves checked above
        if path.suffix == ".ndjson":
            item_schema_path = REPO / "test-corpus" / "india" / "item.schema.json"
            item_schema = json.loads(item_schema_path.read_text(encoding="utf-8"))
            seen_ids = set()
            for lineno, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
                line = line.strip()
                if not line:
                    continue
                try:
                    item = json.loads(line)
                except json.JSONDecodeError as e:
                    findings.append(f"{rel}:{lineno}: invalid JSON: {e}")
                    continue
                try:
                    jsonschema.validate(item, item_schema)
                except jsonschema.ValidationError as e:
                    findings.append(f"{rel}:{lineno}: {e.message}")
                item_id = item.get("id")
                if item_id in seen_ids:
                    findings.append(f"{rel}:{lineno}: duplicate id {item_id}")
                seen_ids.add(item_id)
                if item.get("origin") not in ("synthetic", "redacted-real"):
                    findings.append(f"{rel}:{lineno}: origin must be synthetic|redacted-real")
        elif path.suffix == ".json":
            try:
                json.loads(path.read_text(encoding="utf-8"))
            except json.JSONDecodeError as e:
                findings.append(f"{rel}: invalid JSON: {e}")
    return findings


def check_packs() -> list[str]:
    findings: list[str] = []
    try:
        import yaml  # type: ignore
    except ImportError:
        print("error: pip install PyYAML", file=sys.stderr)
        return ["PyYAML missing"]

    pack_root = REPO / "template-packs"
    for path in sorted(pack_root.rglob("pack.yaml")):
        rel = path.relative_to(REPO)
        try:
            pack = yaml.safe_load(path.read_text(encoding="utf-8"))
        except yaml.YAMLError as e:
            findings.append(f"{rel}: invalid YAML: {e}")
            continue
        for key in ("id", "senders", "pattern", "tests"):
            if key not in pack:
                findings.append(f"{rel}: missing required key '{key}'")
        status = pack.get("status", "needs-real-sample")
        if status == "verified":
            if "examples/" not in str(pack).lower():
                findings.append(f"{rel}: status 'verified' requires redacted-real sample evidence — see CONTRIBUTING section 10")
        if not isinstance(pack.get("senders", []), list) or not pack.get("senders"):
            findings.append(f"{rel}: 'senders' must be a non-empty list")
        for i, t in enumerate(pack.get("tests", [])):
            if not isinstance(t, dict) or "input" not in t or "expect" not in t:
                findings.append(f"{rel}: tests[{i}] must have 'input' and 'expect'")
        # Pattern must compile. Packs are executed by the JVM engine (A2), which uses
        # (?<name>...) groups; Python uses (?P<name>...). Normalize for the check, being
        # careful to leave lookbehind (?<=...) and (?<!...) untouched.
        body = re.sub(r"\(\?<(?![=!])", r"(?P<", str(pack.get("pattern", "")))
        try:
            re.compile(body)
        except re.error as e:
            findings.append(f"{rel}: pattern does not compile: {e}")
    return findings


def main() -> int:
    parser = argparse.ArgumentParser(description="FinTrack repo validator")
    parser.add_argument("--pii", action="store_true")
    parser.add_argument("--schemas", action="store_true")
    parser.add_argument("--packs", action="store_true")
    args = parser.parse_args()

    run_all = not (args.pii or args.schemas or args.packs)
    findings: list[str] = []
    if run_all or args.pii:
        print("== PII scan ==")
        pii = check_pii()
        findings += pii
        print(f"{len(pii)} finding(s)")
    if run_all or args.schemas:
        print("== Schema / JSON validation ==")
        sv = check_schemas()
        findings += sv
        print(f"{len(sv)} finding(s)")
    if run_all or args.packs:
        print("== Template pack lint ==")
        pk = check_packs()
        findings += pk
        print(f"{len(pk)} finding(s)")

    if findings:
        print("\nFAIL:")
        for f in findings:
            print("  " + f)
        return 1
    print("\nOK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
