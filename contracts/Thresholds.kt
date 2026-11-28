// FinTrack Contracts v1 — Confidence thresholds (PLAN §6). Owner: A0.
// A10 tunes these on the corpus. Below threshold → Needs Attention, never silent guess.

package fintrack.contracts

object Thresholds {
    const val PARSE_AUTO_ACCEPT = 0.90
    const val CATEGORY_AUTO_ACCEPT = 0.80
}
