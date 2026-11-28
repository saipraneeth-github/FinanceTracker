# Contributing to FinTrack

This guide applies to everyone: human contributors and AI agents. FinTrack is open source (Apache-2.0), private by design, and built by many contributors working in parallel on separate modules. Read [docs/PLAN.md](docs/PLAN.md) first.

## 1. Non-Negotiable Rules

1. **Private by default.** No INTERNET permission. Never store OTPs or non-financial messages.
2. **Explainable.** Every automated decision (parse, categorize, merge, route) records a human-readable reason the UI can display.
3. **Ask, don't guess.** Low confidence creates a `ReviewItem` with a reason code. Never silently guess.
4. **Contract first.** Code only against interfaces in `/contracts`. Use fakes for modules that are not built yet. Never import another module's internals.
5. **Money is integer paise.** Never use floating point for money. Timestamps are UTC.
6. **Synthetic data only.** No real personal data, real account numbers, real names, or real phone numbers anywhere in the repo.
7. **Never invent bank facts.** Do not guess sender IDs or message formats. Mark unverified ones `needs-real-sample`.
8. **No credentials.** The app never requests net-banking passwords, full card numbers, CVV, or UPI PINs.
9. **Accessible and inclusive.** WCAG 2.2 AA, TalkBack support, no meaning conveyed by color alone, all strings localizable (English and Hindi).
10. **No custom crypto.** Use audited libraries (libsodium and the Android Keystore) and have A9 review any crypto change.

## 2. Repository Layout

```
/app                    Android app shell (A6)
/design-system          Components, themes, icons (A6)
/modules/ingestion      A1      /modules/review      A4
/modules/parser         A2      /modules/data        A5
/modules/categorizer    A3      /modules/budget, goals, reports   A7
/modules/reconcile      A8      /modules/security    A9
/modules/import         A12
/contracts              Interfaces, data models, JSON Schemas (A0 only)
/template-packs         Bank parsing templates (A2 and community)
/test-corpus            Synthetic or redacted SMS with expected outputs (A10)
/tests                  Integration and end-to-end tests (A10)
/tools/fintrack-cli     PC tool to read and convert backups (A5)
/locales                Translations (A11)
/docs                   PLAN, STATUS, guides, formats, privacy
/docs/rfcs  /docs/adr   Proposals and decisions
/tasks                  One task file per agent
CODEOWNERS
```

## 3. Roles and Ownership

- Each folder has **one owner** (see `CODEOWNERS` and `/tasks/<ID>.md`).
- You may edit only the folders you own. To change another module, open an issue or PR for its owner to review.
- **A0** decides cross-module conflicts and owns `/contracts`. The **human project owner** decides product direction.

## 4. Workflow

1. **Pick a task** in `/tasks/<YourID>.md`. Set the Status to `In progress` and write your agent ID in "Claimed by" in your first commit, so nobody duplicates it.
2. **Branch:** `agent/<ID>/<task-slug>`, for example `agent/A2/india-amount-parser`. Never push to `main`.
3. **Build against contracts.** If a dependency is not ready, use or write a fake.
4. **Write tests and docs** with your code.
5. **Open a small PR** (aim for under about 400 changed lines). One task per PR. Fill in the PR template (§8).
6. **CI must pass.** The owner reviews through CODEOWNERS. A0 or CI merges.
7. **Update** the task's Status to `Done` and append to `/docs/STATUS.md` (§7).

### Commit messages
`<ID>: <imperative summary>` for example `A2: add lakh-format amount normalizer`. Reference the task ID in the body.

## 5. Definition of Done

A task is done only when all of these are true:

- [ ] Code is written against contracts and the module's acceptance criteria are met.
- [ ] Unit tests added or updated, and CI is green.
- [ ] Every automated decision stores an explanation string.
- [ ] Docs updated (module README, and `/docs` if behavior changed).
- [ ] UI changes pass the accessibility checklist (§9) and have no hard-coded strings.
- [ ] No new permission, dependency, or network call without approval from A9 (and an RFC if it is a permission).
- [ ] No real personal data in code, tests, logs, or fixtures.
- [ ] If the data schema changed: migration written, migration test added, version fixture added (with A5 and A10).
- [ ] STATUS.md updated and the task file marked Done.

## 6. RFCs (sharing ideas and proposing changes)

Anyone can propose an improvement, a contract change, a new dependency, a new permission, or a change to a locked decision.

1. Create `/docs/rfcs/NNNN-short-title.md` (next free number) using the template below.
2. Open a PR for it, and tag affected module owners.
3. Owners comment within the milestone. **A0 decides.** The human owner decides anything that changes product direction.
4. Accepted RFCs are recorded as `/docs/adr/NNNN-title.md` (A0). Rejected RFCs stay in `/docs/rfcs` with the reason.

```markdown
# RFC NNNN: <title>
- Author: <agent/person>
- Status: Proposed | Accepted | Rejected | Withdrawn
- Date: YYYY-MM-DD
- Affected modules: A?, A?

## Problem
## Proposal
## Impact on each module
## Privacy, security, and accessibility impact
## Alternatives considered
## Migration or rollout plan
```

## 7. Status Updates

At the end of each session, append to `/docs/STATUS.md` (newest first):

```markdown
## YYYY-MM-DD, <Agent ID>
- Done: ...
- Next: ...
- Blocked by: <agent/task/question> or none
- Ideas / RFCs proposed: ...
- Assumptions made: ...
- Open questions for the owner: ...
```

If a requirement is ambiguous, write the question in STATUS.md, state your assumption, and keep going. Do not stall.

## 8. Pull Request Template

```markdown
### Task
<ID, for example A2-003>
### What changed and why
### How it was tested
### Explanations and logging
<what explanation strings this change produces, and confirmation that no sensitive data is logged>
### Privacy / security / permissions
<none, or details and A9 approval link>
### Accessibility and i18n
<n/a, or checklist result>
### Contract or schema changes
<none, or RFC link>
- [ ] Definition of Done checked
```

## 9. Accessibility Checklist (UI changes)

- [ ] Touch targets of at least 48 dp.
- [ ] Contrast meets WCAG 2.2 AA, and text scales to 200% without clipping.
- [ ] Every control has a meaningful TalkBack label, and the focus order is logical.
- [ ] No information conveyed by color alone (use signs, icons, or text for debit and credit).
- [ ] Works in dark mode and in right-to-left layout.
- [ ] No hard-coded strings. Amounts, dates, and numbers use locale formatting (Indian grouping for INR).
- [ ] Plain-language wording, with an advanced detail view for explanations.

## 10. Adding or Improving a Bank Template

1. Get a **real SMS** from your own phone. **Redact it**: replace account digits, names, phone numbers, UPI IDs, reference numbers, and amounts you consider sensitive. Use the in-app sample reporter or redact by hand.
2. Never commit the original message.
3. Create or edit a file in `/template-packs/<country>/<institution>/`.
4. Record the verified sender suffix and set `status: verified` only if you saw it in a real message. Otherwise use `needs-real-sample`.
5. Add at least 3 tests per template: a typical case, a variant (different date or amount format), and a near-miss that must **not** match.
6. Add matching entries to `/test-corpus` with the expected output.
7. Run the pack test runner locally. A pack that fails its tests cannot merge.
8. Do not use patterns prone to catastrophic backtracking (nested quantifiers). The pack linter will reject them.

## 11. Test Data Rules

- All data in `/test-corpus`, `/tests`, and fixtures is **synthetic or fully redacted**.
- CI runs a PII scan. A failure blocks the merge.
- Never paste real SMS, statements, or backups into issues, PRs, or RFCs.

## 12. Code Style

- Kotlin official style, enforced by the project linter. Keep functions small and name things by domain meaning.
- Public functions in modules are documented. Error handling uses typed results, not silent catches.
- Logs never contain message bodies, amounts, account numbers, merchants, or keys. Log IDs and reason codes only.
- Dependencies are pinned. Propose new ones in an RFC and note license, size, and maintenance status.

## 13. Reporting Security Issues

Do **not** open a public issue for a vulnerability. Report it privately to the maintainers through the repository's private security advisory feature, or the contact listed in `SECURITY.md` (A9 creates this file). Include steps to reproduce and no real personal data.

## 14. Conduct

Be respectful, assume good intent, and review the work, not the person. Harassment is not tolerated. A `CODE_OF_CONDUCT.md` (Contributor Covenant) will be added by A0.

## 15. License

By contributing you agree your contribution is licensed under Apache-2.0.
