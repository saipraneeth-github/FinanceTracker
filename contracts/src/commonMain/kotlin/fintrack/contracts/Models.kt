// FinTrack Contracts v1 — Data models (PLAN §8). Owner: A0.
// Kotlin Multiplatform-ready. No Android dependencies. Money = integer paise.

@file:OptIn(kotlin.time.ExperimentalTime::class)

package fintrack.contracts

import kotlin.time.Instant

typealias Id = String // UUID, stable across backup/restore

enum class AccountType { BANK, CARD, WALLET, CASH }

data class Account(
    val id: Id,
    val name: String,
    val type: AccountType,
    val institution: String,
    val last4: String? = null,
    val currency: String = "INR",
    val openingBalanceMinor: Long = 0,
    val archived: Boolean = false,
)

enum class Direction { DEBIT, CREDIT }

enum class TxStatus { CONFIRMED, PENDING_REVIEW, IGNORED }

enum class TxSource { SMS, NOTIFICATION, MANUAL, IMPORT }

data class Confidence(val parse: Double, val category: Double)

data class Transaction(
    val id: Id,
    val accountId: Id,
    val direction: Direction,
    val amountMinor: Long, // integer paise, never Float
    val currency: String = "INR",
    val occurredAt: Instant, // UTC
    val occurredTz: String = "Asia/Kolkata",
    val merchantId: Id? = null,
    val rawMerchant: String? = null,
    val categoryId: Id? = null,
    val note: String? = null,
    val balanceAfterMinor: Long? = null,
    val refId: String? = null,
    val status: TxStatus = TxStatus.CONFIRMED,
    val source: TxSource = TxSource.SMS,
    val sourceMessageId: Id? = null,
    val templateId: String? = null,
    val importBatchId: Id? = null,
    val confidence: Confidence? = null,
    val explanation: String = "",
    val linkedTxId: Id? = null,
    val isTransfer: Boolean = false,
    val tags: List<String> = emptyList(),
)

data class SourceMessage(
    val id: Id,
    val sender: String,
    val receivedAt: Instant,
    val bodyRedacted: String,
    val bodyEncrypted: String? = null, // raw body, only if user opted in
    val hash: String, // hash(sender, timestamp, normalized body) for dedup
    val processedAt: Instant? = null,
)

data class Merchant(
    val id: Id,
    val canonicalName: String,
    val aliases: List<String> = emptyList(),
    val defaultCategoryId: Id? = null,
)

data class Category(
    val id: Id,
    val name: String,
    val parentId: Id? = null,
    val icon: String = "",
    val kind: CategoryKind = CategoryKind.EXPENSE,
)

enum class CategoryKind { EXPENSE, INCOME, TRANSFER }

enum class MatcherField { MERCHANT, AMOUNT, ACCOUNT, DIRECTION, NOTE, SENDER }

enum class MatcherOp { EQUALS, CONTAINS, STARTS_WITH, REGEX, GT, LT }

data class Matcher(val field: MatcherField, val op: MatcherOp, val value: String)

enum class RuleActionType { SET_CATEGORY, SET_MERCHANT, MARK_TRANSFER, IGNORE }

data class RuleAction(val type: RuleActionType, val categoryId: Id? = null, val merchant: String? = null)

data class Rule(
    val id: Id,
    val matchers: List<Matcher>,
    val action: RuleAction,
    val priority: Int = 0,
    val createdFrom: RuleSource = RuleSource.USER,
)

enum class RuleSource { USER, AUTO }

data class Budget(
    val id: Id,
    val categoryId: Id,
    val period: String, // e.g. "2025-06"
    val amountMinor: Long,
    val rollover: Boolean = false,
)

data class Goal(
    val id: Id,
    val name: String,
    val targetMinor: Long,
    val savedMinor: Long = 0,
    val deadline: Instant? = null,
    val linkedAccountId: Id? = null,
)

data class ImportBatch(
    val id: Id,
    val source: String,
    val profileId: String? = null,
    val createdAt: Instant,
    val counts: Map<String, Int> = emptyMap(),
    val undoneAt: Instant? = null,
)

data class TemplatePack(
    val id: String,
    val version: Int,
    val country: String,
    val institution: String,
    val senders: List<String>,
    val templates: List<String> = emptyList(), // template IDs
)
