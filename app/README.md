# App Shell (A6)
Owns: `/app`, `/design-system`. Android app + design system. Build against `/contracts` with fakes.
See `/tasks/A6.md`. WCAG 2.2 AA, no hard-coded strings, no color-only meaning.

## A6-002 (in progress)
Plain-view navigation shell (`Home`, `Transactions`, `Needs Attention`, `Settings`) wired to contract fakes and synthetic records. English and Hindi app strings included. Amounts use Indian grouping via `AmountFormatter`. No INTERNET permission, backup excluded, Play-first declarations tracked separately. On-device TalkBack/low-end pass remains before marking Done.
