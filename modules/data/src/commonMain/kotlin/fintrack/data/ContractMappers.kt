// FinTrack row <-> contract mappers (A5-003 phase 1). Owner: A5.
// Pure Kotlin, no Android imports: unit-testable on the JVM.
// Money: integer minor units (Long). Timestamps: ISO-8601 UTC text (sortable). IDs: UUID strings.
// Unknown values / type drift fail LOUDLY — never guess a direction, enum, or timestamp.
package fintrack.data

import fintrack.contracts.Account
import fintrack.contracts.AccountType
import fintrack.contracts.Confidence
import fintrack.contracts.Direction
import fintrack.contracts.ReasonCode
import fintrack.contracts.Resolution
import fintrack.contracts.ReviewItem
import fintrack.contracts.Transaction
import fintrack.contracts.TxSource
import fintrack.contracts.TxStatus
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject

/** A database row as decoded by callers (Cursor.getString/getLong/getInt/getDouble...). */
typealias Row = Map<String, Any?>

class RowMappingException(message: String, cause: Throwable? = null) : IllegalArgumentException(message, cause)

private val json = Json { ignoreUnknownKeys = false; isLenient = false }

// ---------- scalar readers (strict) ----------

private fun Row.bool01(col: String): Boolean = when (val v = this[col]) {
    null -> throw RowMappingException("missing required 0/1 column '$col'")
    is Boolean -> v
    is Int -> when (v) { 0 -> false; 1 -> true; else -> throw RowMappingException("column '$col' not 0/1: $v") }
    is Long -> when (v) { 0L -> false; 1L -> true; else -> throw RowMappingException("column '$col' not 0/1: $v") }
    is Double -> when (v) { 0.0 -> false; 1.0 -> true; else -> throw RowMappingException("column '$col' not 0/1: $v") }
    is String -> when (v.trim()) { "0" -> false; "1" -> true; else -> throw RowMappingException("column '$col' not 0/1: '$v'") }
    else -> throw RowMappingException("column '$col' has unexpected type ${v::class.simpleName}")
}

private fun Row.optBool01(col: String): Boolean? = this[col]?.let { bool01(col) }

private fun Row.reqString(col: String): String = this[col] as? String
    ?: throw RowMappingException("missing required text column '$col'")

private fun Row.optString(col: String): String? = when (val v = this[col]) { null -> null; is String -> v; else -> v.toString() }

private fun asLong(v: Any, col: String): Long = when (v) {
    is Long -> v
    is Int -> v.toLong()
    is Short -> v.toLong()
    is Byte -> v.toLong()
    is Double -> if (v == kotlin.math.floor(v) && !v.isNaN() && !v.isInfinite()) v.toLongExact() else throw RowMappingException("column '$col' not an integer: $v")
    is Float -> if (v == Math.floor(v.toDouble()).toFloat()) v.toLong() else throw RowMappingException("column '$col' not an integer: $v")
    is String -> v.trim().toLongOrNull() ?: throw RowMappingException("column '$col' not an integer: '$v'")
    else -> throw RowMappingException("column '$col' has unexpected type ${v::class.simpleName}")
}

private fun Row.reqLong(col: String): Long = this[col]?.let { asLong(it, col) }
    ?: throw RowMappingException("missing required integer column '$col'")

private fun Row.optLong(col: String): Long? = this[col]?.let { asLong(it, col) }

private fun Row.optDouble(col: String): Double? = when (val v = this[col]) {
    null -> null
    is Double -> v
    is Int -> v.toDouble()
    is Long -> v.toDouble()
    is Float -> v.toDouble()
    is String -> v.trim().toDoubleOrNull() ?: throw RowMappingException("column '$col' not a number: '$v'")
    else -> throw RowMappingException("column '$col' has unexpected type ${v::class.simpleName}")
}

private fun Row.reqInstant(col: String): Instant {
    val text = reqString(col)
    return try { Instant.parse(text) } catch (e: Exception) { throw RowMappingException("column '$col' is not an ISO-8601 instant: '$text'", e) }
}

private fun Row.optInstant(col: String): Instant? = reqInstantOrNull(col)

private fun Row.reqInstantOrNull(col: String): Instant? = this[col]?.let { reqInstant(col) }

private fun Row.enumExact(col: String, allowed: Set<String>): String {
    val raw = reqString(col)
    if (raw !in allowed) throw RowMappingException("column '$col' has unexpected value '$raw' (allowed: ${allowed.sorted().joinToString()})")
    return raw
}

private fun stringsToJsonArray(values: List<String>): String =
    buildJsonArray { values.forEach { add(JsonPrimitive(it)) } }.toString()

private fun jsonArrayToStrings(text: String?, col: String): List<String> {
    if (text == null || text.isBlank()) return emptyList()
    val parsed = try { json.parseToJsonElement(text) } catch (e: Exception) {
        throw RowMappingException("column '$col' is not valid JSON: '$text'", e)
    }
    val array = parsed as? JsonArray ?: throw RowMappingException("column '$col' is not a JSON array")
    return array.map { element -> (element as? JsonPrimitive)?.contentOrNullSafe() ?: throw RowMappingException("column '$col' contains a non-string element") }
}

private fun JsonPrimitive.contentOrNullSafe(): String? = if (isString) content else null

// ---------- enums ----------

private fun directionToDb(d: Direction) = when (d) { Direction.DEBIT -> "debit"; Direction.CREDIT -> "credit" }
private fun directionFromDb(raw: String) = when (raw) { "debit" -> Direction.DEBIT; "credit" -> Direction.CREDIT; else -> throw RowMappingException("unknown direction '$raw'") }
private val DIRECTIONS = setOf("debit", "credit")

private fun statusToDb(s: TxStatus) = when (s) {
    TxStatus.CONFIRMED -> "confirmed"
    TxStatus.PENDING_REVIEW -> "pending_review"
    TxStatus.IGNORED -> "ignored"
}
private fun statusFromDb(raw: String) = when (raw) {
    "confirmed" -> TxStatus.CONFIRMED
    "pending_review" -> TxStatus.PENDING_REVIEW
    "ignored" -> TxStatus.IGNORED
    else -> throw RowMappingException("unknown status '$raw'")
}
private val STATUSES = setOf("confirmed", "pending_review", "ignored")

private fun sourceToDb(s: TxSource) = when (s) {
    TxSource.SMS -> "sms"
    TxSource.NOTIFICATION -> "notification"
    TxSource.MANUAL -> "manual"
    TxSource.IMPORT -> "import"
}
private fun sourceFromDb(raw: String) = when (raw) {
    "sms" -> TxSource.SMS
    "notification" -> TxSource.NOTIFICATION
    "manual" -> TxSource.MANUAL
    "import" -> TxSource.IMPORT
    else -> throw RowMappingException("unknown source '$raw'")
}
private val SOURCES = setOf("sms", "notification", "manual", "import")

private fun accountTypeToDb(t: AccountType) = when (t) {
    AccountType.BANK -> "bank"
    AccountType.CARD -> "card"
    AccountType.WALLET -> "wallet"
    AccountType.CASH -> "cash"
}
private fun accountTypeFromDb(raw: String) = when (raw) {
    "bank" -> AccountType.BANK
    "card" -> AccountType.CARD
    "wallet" -> AccountType.WALLET
    "cash" -> AccountType.CASH
    else -> throw RowMappingException("unknown account type '$raw'")
}
private val ACCOUNT_TYPES = setOf("bank", "card", "wallet", "cash")

// ---------- Resolution codec (strict; unknown payloads raise) ----------

private const val RES_CONFIRM = "Confirm"
private const val RES_EDIT = "Edit"
private const val RES_SET_CATEGORY = "SetCategory"
private const val RES_MARK_TRANSFER = "MarkTransfer"
private const val RES_MERGE = "Merge"
private const val RES_IGNORE = "Ignore"

fun resolutionToRow(r: Resolution): Pair<String, String> {
    val obj: JsonObject
    val type: String
    when (r) {
        is Resolution.Confirm -> { type = RES_CONFIRM; obj = buildJsonObject { put("explanation", JsonPrimitive(r.explanation)) } }
        is Resolution.Edit -> { type = RES_EDIT; obj = buildJsonObject { put("fields", JsonObject(r.fields.mapValues { JsonPrimitive(it.value) })) } }
        is Resolution.SetCategory -> { type = RES_SET_CATEGORY; obj = buildJsonObject { put("category_id", JsonPrimitive(r.categoryId)) } }
        is Resolution.MarkTransfer -> { type = RES_MARK_TRANSFER; obj = buildJsonObject { r.linkedTxId?.let { put("linked_tx_id", JsonPrimitive(it)) } } }
        is Resolution.Merge -> { type = RES_MERGE; obj = buildJsonObject { put("other_id", JsonPrimitive(r.otherId)) } }
        is Resolution.Ignore -> { type = RES_IGNORE; obj = buildJsonObject { put("reason", JsonPrimitive(r.reason)) } }
    }
    return type to obj.toString()
}

fun resolutionFromRow(type: String?, payload: String?): Resolution? {
    if (type == null && (payload == null || payload.isBlank())) return null
    val rawType = type ?: throw RowMappingException("resolution payload present without resolution_type")
    val rawJson = payload ?: throw RowMappingException("resolution_type '$rawType' present without resolution_json")
    val obj = try { json.parseToJsonElement(rawJson).jsonObject } catch (e: Exception) {
        throw RowMappingException("resolution_json for '$rawType' is not a JSON object: '$rawJson'", e)
    }
    fun str(key: String, required: Boolean = true): String? {
        val el = obj[key]
        if (el == null) { if (required) throw RowMappingException("resolution '$rawType' missing '$key'"); return null }
        return (el as? JsonPrimitive)?.content ?: throw RowMappingException("resolution '$rawType' '$key' is not a string")
    }
    return when (rawType) {
        RES_CONFIRM -> Resolution.Confirm(explanation = str("explanation", required = false) ?: "")
        RES_EDIT -> {
            val fieldsEl = obj["fields"] ?: throw RowMappingException("resolution 'Edit' missing 'fields'")
            val fieldsObj = try { fieldsEl.jsonObject } catch (e: Exception) { throw RowMappingException("resolution 'Edit' fields is not an object", e) }
            Resolution.Edit(fieldsObj.mapValues { (_, v) -> (v as? JsonPrimitive)?.content ?: throw RowMappingException("resolution 'Edit' field value is not a string") })
        }
        RES_SET_CATEGORY -> Resolution.SetCategory(categoryId = str("category_id")!!)
        RES_MARK_TRANSFER -> Resolution.MarkTransfer(linkedTxId = str("linked_tx_id", required = false))
        RES_MERGE -> Resolution.Merge(otherId = str("other_id")!!)
        RES_IGNORE -> Resolution.Ignore(reason = str("reason", required = false) ?: "")
        else -> throw RowMappingException("unsupported resolution type '$rawType' (preserve the DB row; refusing to guess)")
    }
}

// ---------- Account ----------

fun accountToRow(account: Account, updatedAt: String): Row {
    if (account.openingBalanceMinor < 0) throw RowMappingException("openingBalanceMinor must be >= 0, was ${account.openingBalanceMinor}")
    if (account.currency.length != 3) throw RowMappingException("currency must be a 3-letter code, was '${account.currency}'")
    if (account.last4 != null && !Regex("[0-9]{4}").matches(account.last4)) throw RowMappingException("last4 must be exactly 4 digits, was '${account.last4}'")
    return mapOf(
        "id" to account.id,
        "name" to account.name,
        "type" to accountTypeToDb(account.type),
        "institution" to account.institution,
        "last4" to account.last4,
        "currency" to account.currency,
        "opening_balance_minor" to account.openingBalanceMinor,
        "archived" to (if (account.archived) 1 else 0),
        "updated_at" to updatedAt,
    )
}

fun accountFromRow(row: Row): Account = Account(
    id = row.reqString("id"),
    name = row.reqString("name"),
    type = accountTypeFromDb(row.enumExact("type", ACCOUNT_TYPES)),
    institution = row.reqString("institution"),
    last4 = row.optString("last4"),
    currency = row.optString("currency") ?: "INR",
    openingBalanceMinor = row.reqLong("opening_balance_minor"),
    archived = row.bool01("archived"),
)

// ---------- Transaction ----------

fun transactionToRow(tx: Transaction, createdAt: String, updatedAt: String): Row {
    if (tx.amountMinor < 0) throw RowMappingException("amountMinor must be >= 0, was ${tx.amountMinor}")
    if (tx.currency.length != 3) throw RowMappingException("currency must be a 3-letter code, was '${tx.currency}'")
    return mapOf(
        "id" to tx.id,
        "account_id" to tx.accountId,
        "direction" to directionToDb(tx.direction),
        "amount_minor" to tx.amountMinor,
        "currency" to tx.currency,
        "occurred_at" to tx.occurredAt.toString(),
        "occurred_tz" to tx.occurredTz,
        "merchant_id" to tx.merchantId,
        "raw_merchant" to tx.rawMerchant,
        "category_id" to tx.categoryId,
        "note" to tx.note,
        "balance_after_minor" to tx.balanceAfterMinor,
        "ref_id" to tx.refId,
        "status" to statusToDb(tx.status),
        "source" to sourceToDb(tx.source),
        "source_message_id" to tx.sourceMessageId,
        "template_id" to tx.templateId,
        "import_batch_id" to tx.importBatchId,
        "confidence_parse" to tx.confidence?.parse,
        "confidence_category" to tx.confidence?.category,
        "explanation" to tx.explanation,
        "linked_tx_id" to tx.linkedTxId,
        "is_transfer" to (if (tx.isTransfer) 1 else 0),
        "tags_json" to stringsToJsonArray(tx.tags),
        "created_at" to createdAt,
        "updated_at" to updatedAt,
    )
}

fun transactionFromRow(row: Row): Transaction {
    val parse = row.optDouble("confidence_parse")
    val category = row.optDouble("confidence_category")
    val confidence = if (parse != null || category != null) Confidence(parse ?: 0.0, category ?: 0.0) else null
    return Transaction(
        id = row.reqString("id"),
        accountId = row.reqString("account_id"),
        direction = directionFromDb(row.enumExact("direction", DIRECTIONS)),
        amountMinor = row.reqLong("amount_minor"),
        currency = row.optString("currency") ?: "INR",
        occurredAt = row.reqInstant("occurred_at"),
        occurredTz = row.optString("occurred_tz") ?: "Asia/Kolkata",
        merchantId = row.optString("merchant_id"),
        rawMerchant = row.optString("raw_merchant"),
        categoryId = row.optString("category_id"),
        note = row.optString("note"),
        balanceAfterMinor = row.optLong("balance_after_minor"),
        refId = row.optString("ref_id"),
        status = statusFromDb(row.enumExact("status", STATUSES)),
        source = sourceFromDb(row.enumExact("source", SOURCES)),
        sourceMessageId = row.optString("source_message_id"),
        templateId = row.optString("template_id"),
        importBatchId = row.optString("import_batch_id"),
        confidence = confidence,
        explanation = row.optString("explanation") ?: "",
        linkedTxId = row.optString("linked_tx_id"),
        isTransfer = row.bool01("is_transfer"),
        tags = jsonArrayToStrings(row.optString("tags_json"), "tags_json"),
    )
}

// ---------- ReviewItem ----------

fun reviewItemToRow(item: ReviewItem): Row {
    // Caller supplies INSERT-time columns; resolution is split into type + json.
    val (type, payload) = item.resolution?.let { resolutionToRow(it) } ?: (null to null)
    return mapOf(
        "id" to item.id,
        "tx_id" to item.txId,
        "message_id" to item.messageId,
        "reason_code" to item.reasonCode.name,
        "suggested_fix" to item.suggestedFix,
        "created_at" to item.createdAt.toString(),
        "resolved_at" to item.resolvedAt?.toString(),
        "resolution_type" to type,
        "resolution_json" to payload,
    )
}

fun reviewItemFromRow(row: Row): ReviewItem {
    val reasonRaw = row.reqString("reason_code")
    val reason = ReasonCode.entries.firstOrNull { it.name == reasonRaw }
        ?: throw RowMappingException("unknown review reason_code '$reasonRaw'")
    return ReviewItem(
        id = row.reqString("id"),
        txId = row.optString("tx_id"),
        messageId = row.optString("message_id"),
        reasonCode = reason,
        suggestedFix = row.optString("suggested_fix"),
        createdAt = row.reqInstant("created_at"),
        resolvedAt = row.optInstant("resolved_at"),
        resolution = resolutionFromRow(row.optString("resolution_type"), row.optString("resolution_json")),
    )
}
