#!/usr/bin/env python3
"""Play-aware manifest and network-surface gate (A9-002).

Fails if:
  1. Any AndroidManifest declares a forbidden network permission (INTERNET and friends).
  2. Any AndroidManifest declares an unapproved permission (approval table is intentionally empty at M0/M1 until the owning RFC + A9 approval lands).
  3. Source/Gradle files reference banned network libraries or socket APIs.

`--all`    : source manifests + network scan (local/repo-checks, no build needed)
`--merged` : additionally require and inspect Gradle's merged manifests after a build

Exit codes: 0 clean, 1 violations, 2 misuse/build output missing.
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
SKIP_PARTS = {".git", "build", "node_modules", ".gradle", "Unselected files"}

FORBIDDEN_NETWORK = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_NETWORK_STATE",
    "android.permission.CHANGE_WIFI_STATE",
    "android.permission.NEARBY_WIFI_DEVICES",
}

# Intentionally empty. Adding a permission requires the owning RFC and written A9 approval.
# At M1, READ_SMS/RECEIVE_SMS will be added only after the permission RFC is merged.
APPROVED_PERMISSIONS: dict[str, str] = {}

BANNED_SOURCE_PATTERNS = [
    (re.compile(r"\bokhttp3\.|com\.squareup\.okhttp"), "OkHttp"),
    (re.compile(r"\bretrofit2\.|com\.squareup\.retrofit"), "Retrofit"),
    (re.compile(r"\bio\.ktor\.client\b"), "Ktor client"),
    (re.compile(r"\b(java\.net\.)?(Http|URL|Https)Connection\b"), "java.net HTTP connection"),
    (re.compile(r"\bHttpURLConnection\b"), "java.net HttpURLConnection"),
    (re.compile(r"\b(Socket|ServerSocket)\s*\("), "socket API"),
    (re.compile(r"com\.google\.firebase|firebase\.google\.com"), "Firebase"),
    (re.compile(r"play-services"), "Google Play services"),
]

PERMISSION_RE = re.compile(r"<uses-permission(?:-sdk-\d+)?\b[^>]*android:name\s*=\s*\"([^\"]+)\"", re.IGNORECASE)

def rel(path: Path) -> str:
    return str(path.relative_to(REPO))

def is_skipped(path: Path) -> bool:
    return any(part in SKIP_PARTS for part in path.relative_to(REPO).parts)

def manifest_paths(merged: bool) -> list[Path]:
    source = [p for p in REPO.rglob("AndroidManifest.xml") if not is_skipped(p)]
    if not merged:
        return sorted(source)
    merged_paths = [p for p in REPO.rglob("AndroidManifest.xml")
                    if "build" in p.relative_to(REPO).parts and "merged" in rel(p).lower()]
    return sorted(source + merged_paths)

def check_manifests(paths: list[Path], merged_required: bool) -> list[str]:
    findings: list[str] = []
    if merged_required and not any("build" in p.relative_to(REPO).parts for p in paths):
        print("ERROR: merged manifest not found — run `gradle assembleDebug` before --merged", file=sys.stderr)
        sys.exit(2)
    for path in paths:
        text = path.read_text(encoding="utf-8", errors="ignore")
        for i, line in enumerate(text.splitlines(), 1):
            for m in PERMISSION_RE.finditer(line):
                perm = m.group(1)
                if perm in FORBIDDEN_NETWORK:
                    findings.append(f"{rel(path)}:{i}: forbidden network permission {perm}")
                elif perm not in APPROVED_PERMISSIONS:
                    findings.append(f"{rel(path)}:{i}: unapproved permission {perm} (needs RFC + A9 approval)")
    return findings

def source_scan() -> list[str]:
    findings: list[str] = []
    roots = [REPO / "app" / "src", REPO / "design-system" / "src"] + list((REPO / "modules").glob("*/src"))
    files = list(roots)
    gradle_files = [REPO / "build.gradle.kts", REPO / "settings.gradle.kts", REPO / "gradle" / "libs.versions.toml"]
    gradle_files += list(REPO.glob("modules/*/build.gradle.kts")) + list(REPO.glob("app/build.gradle.kts"))
    files = [p for p in files if p.exists()]
    for root in files:
        for path in root.rglob("*"):
            if not path.is_file() or is_skipped(path):
                continue
            if path.suffix.lower() not in {".kt", ".kts", ".xml"} and path.name not in {"libs.versions.toml"}:
                continue
            check_text(path, findings)
    for path in gradle_files:
        if path.exists():
            check_text(path, findings)
    return findings

def check_text(path: Path, findings: list[str]) -> None:
    try:
        text = path.read_text(encoding="utf-8")
    except UnicodeDecodeError:
        return
    for i, line in enumerate(text.splitlines(), 1):
        if "network-allow:" in line:
            continue
        for pattern, label in BANNED_SOURCE_PATTERNS:
            if pattern.search(line):
                findings.append(f"{rel(path)}:{i}: banned network surface ({label}): {line.strip()[:120]}")

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--merged", action="store_true", help="require and inspect merged manifests from a build")
    parser.add_argument("--all", action="store_true", help="source manifests + banned network surfaces")
    args = parser.parse_args()
    if not args.all and not args.merged:
        args.all = True

    findings: list[str] = []
    paths = manifest_paths(merged=args.merged)
    if args.all or args.merged:
        findings += check_manifests(paths, merged_required=args.merged)
    if args.all:
        findings += source_scan()

    if findings:
        print("FAIL — unapproved permission or network surface:")
        for f in findings:
            print("  " + f)
        return 1
    print("OK — no forbidden/unapproved permissions and no banned network surfaces")
    return 0

if __name__ == "__main__":
    sys.exit(main())
