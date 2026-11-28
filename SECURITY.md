# Security Policy

> Owner: A9 (Security and Privacy). Draft — replace bracketed placeholders before public launch.

## Supported versions

| Version | Supported          |
| ------- | ------------------ |
| 0.x (beta) | Yes — best effort   |
| < 0.x   | No                 |

## Reporting a vulnerability

**Do not open a public issue for a vulnerability.**

Report privately through the repository's private security advisory feature,
or contact: [INSERT PRIVATE CONTACT — e.g. security@YOUR_DOMAIN or GitHub private advisory].

Include:
- Steps to reproduce (with synthetic data only — never real personal data)
- Affected version / commit
- Impact assessment if known

## Response targets

- Acknowledgement: within 3 business days
- Triage and severity assessment: within 7 business days
- Fix and release: coordinated with the reporter; target 30 days for high severity

## Disclosure policy

- Confirmed vulnerabilities are fixed in a private branch, released with signed artifacts,
  and disclosed with a changelog entry.
- Where relevant, the advisory notes which backups or exports are affected.
- Because FinTrack has no server, there is no centrally held data breach. If a backup file
  or phone is lost, the notice advises users to change the passphrase, create a new backup,
  and delete old copies.

## Scope

In scope: the Android app, `fintrack-cli`, template packs, `.ftbk` reader/writer, importers.
Out of scope: attacks requiring a fully compromised OS (see threat model §3), third-party
cloud apps, and social engineering of users.

See [docs/privacy/threat-model.md](docs/privacy/threat-model.md) for the full threat model.
