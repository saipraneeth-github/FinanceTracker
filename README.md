# FinTrack

An open, private, on-device Android app that reads bank and credit-card SMS, builds a clean
ledger automatically, and asks you only about what it cannot figure out. All data stays on
the phone. Everything can be exported or restored on a new phone from one encrypted file.

> Working name: FinTrack. Repo: FinanceTracker. Status: Draft v1.0 planning (M0).
> See [docs/PLAN.md](docs/PLAN.md) for the master plan and [CONTRIBUTING.md](CONTRIBUTING.md)
> for how to contribute.

## Quick links

- [Master plan](docs/PLAN.md) · [Kickoff checklist](docs/KICKOFF.md) · [Status log](docs/STATUS.md)
- [`.ftbk` backup spec](docs/formats/ftbk-spec.md) · [Threat model](docs/privacy/threat-model.md) · [Data schema](docs/data-schema.md)
- [Contracts v1](contracts/README.md) · [Agent tasks](tasks/) · [Test corpus](test-corpus/README.md)
- [Security policy](SECURITY.md) · [Code of conduct](CODE_OF_CONDUCT.md)

## Principles

1. **Private by default.** No INTERNET permission. OTPs and non-financial messages are never stored.
2. **Explainable.** Every parse, category, and merge records a human-readable reason.
3. **Ask, don't guess.** Low confidence goes to the Needs Attention queue.
4. **Contract-first.** Agents work in parallel against `/contracts` and fakes.
5. **Portable.** One `.ftbk` file moves everything. Open formats let users leave.

## Build

Requirements: JDK 21 (Temurin), Gradle 8.10.2, Android SDK platform 34. CI pins these exactly.

```bash
# Fast local gates (no Android SDK needed):
python3 tools/validate.py              # PII scan + JSON Schema / corpus NDJSON + pack lint
python3 tools/check_no_internet.py     # no INTERNET/network permissions anywhere

# Full build (CI runs this — .github/workflows/ci.yml):
gradle check assembleDebug
gradle :contracts:jvmTest
```

There is no Gradle wrapper JAR committed yet (see ADR 0001); use a system `gradle` or let CI run it.

## License

Apache-2.0. See [LICENSE](LICENSE).

## Owner actions before public launch

- Supply 20–30 **redacted** real SMS samples per institution (see `test-corpus/README.md`).
- Replace CODEOWNERS placeholders and enable branch protection.
- **Have a qualified lawyer review the privacy notice and DPDP Act compliance** before public release.
