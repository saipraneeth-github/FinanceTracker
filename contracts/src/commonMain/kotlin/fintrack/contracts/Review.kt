// FinTrack Contracts v1 — Review queue types (PLAN §7). Owner: A0.

@file:OptIn(kotlin.time.ExperimentalTime::class)

package fintrack.contracts

import kotlin.time.Instant

enum class ReasonCode {
    UNPARSED_FINANCIAL,
    UNKNOWN_SENDER,
    LOW_PARSE_CONFIDENCE,
    UNKNOWN_MERCHANT,
    LOW_CATEGORY_CONFIDENCE,
    POSSIBLE_DUPLICATE,
    POSSIBLE_TRANSFER,
    AMBIGUOUS_ACCOUNT,
    ANOMALY,
}

data class ReviewItem(
    val id: Id,
    val txId: Id? = null,
    val messageId: Id? = null,
    val reasonCode: ReasonCode,
    val suggestedFix: String? = null,
    val createdAt: Instant,
    val resolvedAt: Instant? = null,
    val resolution: Resolution? = null,
)

sealed interface Resolution {
    data class Confirm(val explanation: String = "") : Resolution
    data class Edit(val fields: Map<String, String>) : Resolution
    data class SetCategory(val categoryId: Id) : Resolution
    data class MarkTransfer(val linkedTxId: Id? = null) : Resolution
    data class Merge(val otherId: Id) : Resolution
    data class Ignore(val reason: String = "") : Resolution
}

// Plain-language labels for the UI (A6/A11 localize these).
fun ReasonCode.plainLabel(): String = when (this) {
    ReasonCode.UNPARSED_FINANCIAL -> "We couldn't read this bank message"
    ReasonCode.UNKNOWN_SENDER -> "Message from an unrecognized sender"
    ReasonCode.LOW_PARSE_CONFIDENCE -> "We weren't sure about the details"
    ReasonCode.UNKNOWN_MERCHANT -> "New merchant — please choose a category"
    ReasonCode.LOW_CATEGORY_CONFIDENCE -> "Category is uncertain"
    ReasonCode.POSSIBLE_DUPLICATE -> "Might be a duplicate"
    ReasonCode.POSSIBLE_TRANSFER -> "Might be a transfer between your accounts"
    ReasonCode.AMBIGUOUS_ACCOUNT -> "We couldn't tell which account this is"
    ReasonCode.ANOMALY -> "Unusual amount or pattern"
}
