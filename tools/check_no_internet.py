#!/usr/bin/env python3
"""Fail the build if any Android manifest anywhere declares INTERNET or network-related permissions.

FinTrack P1 rule (PLAN section 1, CONTRIBUTING section 1): no INTERNET permission, no network calls.
Runs in CI (A10-001) and locally. Exit 0 = clean, 1 = violation.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
FORBIDDEN = (
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_NETWORK_STATE",
    "android.permission.CHANGE_WIFI_STATE",
)

violations: list[str] = []
for manifest in sorted(REPO.rglob("AndroidManifest.xml")):
    if any(part in {".git", "build", "node_modules"} for part in manifest.relative_to(REPO).parts):
        continue
    text = manifest.read_text(encoding="utf-8", errors="ignore")
    for lineno, line in enumerate(text.splitlines(), 1):
        for perm in FORBIDDEN:
            if re.search(re.escape(perm), line, re.IGNORECASE):
                violations.append(f"{manifest.relative_to(REPO)}:{lineno}: forbidden permission {perm}")

if violations:
    print("FAIL — network permission found:")
    for v in violations:
        print("  " + v)
    sys.exit(1)
print("OK — no INTERNET/network permissions in any manifest")
sys.exit(0)
