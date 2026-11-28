# Design System (A6)
Tokens, components, themes. See `/tasks/A6.md`.

## A6-001 (M0) included
- Color, spacing, type and radius tokens in `src/main/res/values[-night]` (light and dark).
- `AmountFormatter` / `AmountText`: amounts always pair a sign and an icon with color (never color alone). INR uses Indian digit grouping; other currencies use western grouping. Money is integer minor units.
- Accessible labels: `AmountText.contentDescription` announces direction and amount; touch targets remain 48 dp minimum.
- App themes `Theme.FinTrack` for light/night.

Not included yet: full component library, Compose migration, Hindi content (A11), TalkBack audit on-device (A6/A11).
