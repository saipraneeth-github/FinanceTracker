# FinTrack Privacy Notice (Draft — PLAIN LANGUAGE, ENGLISH)

> **DRAFT for legal review.** Not for public release until a qualified lawyer reviews the
> privacy notice and the DPDP Act, 2023 compliance statements (see PLAN §4, threat model §5.6,
> and STATUS "Open questions for the owner"). Have it checked before any public launch.
>
> Version: draft 2026-11-28 · Applies to: FinTrack for Android · Owner: A9 (with A11)

## What FinTrack is

FinTrack is a private, on-device app that reads your bank and credit-card SMS on this phone,
builds a clean record of your transactions (a "ledger"), and asks you only about the messages
it cannot understand. **All of your data stays on your phone.** FinTrack has no server, sends
your data nowhere, and has no INTERNET permission.

## What FinTrack reads and keeps

- FinTrack reads SMS messages that look like bank, credit-card, or wallet messages.
- OTP messages, offers, and personal messages are **never stored**.
- FinTrack keeps: the parsed transaction details (date, amount in paise, direction, merchant
  text, account's last 4 digits, reference id, running balance if present), your rules, your
  budgets and goals, and — only if you turn it on in Settings — the **redacted** text of bank
  messages. Redaction removes your account digits, names, UPI ids, reference numbers, and OTPs.
- The raw text of SMS messages is **not kept by default**. You can turn it on in Settings.

## What FinTrack never does

- Never uploads your messages, transactions, or balances anywhere.
- Never asks for net-banking passwords, card PIN, CVV, UPI PIN, or OTP.
- Never shares data with advertisers, brokers, or authorities (it has no way to).
- Never backs up to the cloud on its own. Android Auto Backup is disabled for this app.

## Backups and your data

- Backups (`.ftbk` files) are created **only when you ask**, saved where you choose
  (a folder you pick, including cloud-synced folders), and are **encrypted by default**.
- A backup opens only with your backup passphrase or your printed 24-word recovery key.
  If you lose both, the backup cannot be opened — by you or anyone. This is by design.
- You can delete all data in **Settings → Delete all data**. App copies on this phone are
  removed. Backup files you saved elsewhere are not touched and must be deleted separately
  (FinTrack will remind you).

## Your rights, in plain words

- **See everything FinTrack has:** it is all in the app.
- **Take your data out:** export to `.ftbk`, JSON, or CSV at any time.
- **Erase it:** Delete all data, any time, no conditions.
- **Correct it:** edit any transaction, account, rule, or goal.

## Lawfulness and legal review

Processing happens on-device with your consent, for the single purpose of showing you your own
finances. India's Digital Personal Data Protection Act, 2023 may apply to a public release; the
drafting and review of the final notice is a **launch blocker** tracked in STATUS.md.

## Contact

For privacy questions: see `SECURITY.md` / the contact listed there, or open a private security
advisory on the repository.

## Disclaimer

FinTrack is a tracking tool. It gives no financial, tax, or legal advice.
