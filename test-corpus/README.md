# Test Corpus (A10)

Synthetic or fully redacted data only. CI runs a PII scan — a failure blocks the merge.

## Format

Each item is a JSON file (or NDJSON line) with:

```json
{
  "id": "in-debit-001",
  "origin": "synthetic | redacted-real",
  "sender": "VM-EXBANK",
  "body": "Rs.450.00 debited from A/c XX1234 ...",
  "expected": {
    "filter": "FINANCIAL",
    "parse": { "amountMinor": 45000, "direction": "debit", "accountLast4": "1234" },
    "category": "cat-shopping",
    "route": "ledger | review",
    "reasonCode": null
  }
}
```

Coverage required (A10-003): debit, credit, UPI, card, ATM, NEFT/IMPS/RTGS, standing
instruction, EMI, refund, reversal, failed, balance-only, OTP/promo (must be dropped),
spam mimicking banks, multi-currency, Indian + Western number formats, varied dates,
duplicate alerts, multipart, non-English, emoji, card-bill payment, own-account transfer,
unknown formats.

## Real-sample intake (owner)

1. Copy a real SMS from your own phone.
2. Redact: account/card digits (keep last 4 only if needed), names, phone numbers,
   UPI IDs, reference numbers, OTPs, URLs. Use the in-app sample reporter or redact by hand.
3. Never commit the original. Add the redacted text with `"origin": "redacted-real"`.
4. A pack may be marked `verified` only with `redacted-real` evidence. Otherwise it stays
   `needs-real-sample` (see CONTRIBUTING §10).

Until the owner supplies redacted real samples, all bank packs are `needs-real-sample`
and all examples are labeled `synthetic`.
