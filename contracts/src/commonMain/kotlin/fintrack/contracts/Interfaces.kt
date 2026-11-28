// FinTrack Contracts v1 — Interfaces (PLAN §12). Owner: A0.
// Code only against these. Use Fakes.kt until real modules land.

@file:OptIn(kotlin.time.ExperimentalTime::class)

package fintrack.contracts

import kotlin.time.Instant

// ---- Ingestion (A1) ----
data class RawSms(val id: Id, val sender: String, val body: String, val receivedAt: Instant)

enum class FilterResult { FINANCIAL, OTP, PROMO, PERSONAL, UNKNOWN }

interface MessageSource {
    fun backfill(since: Instant?): kotlinx.coroutines.flow.Flow<RawSms>
    fun incoming(): kotlinx.coroutines.flow.Flow<RawSms>
}

interface MessageFilter {
    fun classify(sms: RawSms): FilterResult
}

// ---- Parsing (A2) ----
data class ParsedFields(
    val amountMinor: Long,
    val direction: Direction,
    val accountLast4: String? = null,
    val merchant: String? = null,
    val refId: String? = null,
    val balanceAfterMinor: Long? = null,
    val occurredAt: Instant? = null,
)

sealed interface ParseResult {
    data class Parsed(val fields: ParsedFields, val confidence: Double, val templateId: String, val explanation: String) : ParseResult
    data class Unparsed(val reason: String, val explanation: String) : ParseResult
}

interface Parser {
    fun parse(sms: RawSms): ParseResult
}

// ---- Categorization (A3) ----
data class CategoryResult(val categoryId: Id?, val confidence: Double, val explanation: String)

interface Categorizer {
    fun categorize(p: ParsedFields): CategoryResult
}

interface RuleEngine {
    fun applyRules(tx: Transaction, rules: List<Rule>): RuleResult
}

data class RuleResult(val ruleId: Id?, val explanation: String)

// ---- Reconciliation (A8) ----
sealed interface ReconcileResult {
    data class Keep(val explanation: String) : ReconcileResult
    data class MergeWith(val otherId: Id, val explanation: String) : ReconcileResult
    data class LinkRefund(val otherId: Id, val explanation: String) : ReconcileResult
    data class MarkTransfer(val otherId: Id, val explanation: String) : ReconcileResult
}

interface Reconciler {
    fun reconcile(tx: Transaction, existing: List<Transaction>): ReconcileResult
}

// ---- Review queue (A4) ----
interface ReviewQueue {
    fun enqueue(item: ReviewItem)
    fun observe(): kotlinx.coroutines.flow.Flow<List<ReviewItem>>
    fun resolve(id: Id, resolution: Resolution, createRule: Boolean)
}

// ---- Backup / Export / Import (A5, A12) ----
data class Progress(val done: Long, val total: Long)

data class BackupOptions(val includeRawMessages: Boolean = false)

enum class RestoreMode { REPLACE, MERGE }

sealed interface Credential {
    data class Passphrase(val value: String) : Credential
    data class RecoveryKey(val words: List<String>) : Credential
}

interface BackupService {
    fun createBackup(opts: BackupOptions): kotlinx.coroutines.flow.Flow<Progress>
    fun restore(file: Any, cred: Credential, mode: RestoreMode): kotlinx.coroutines.flow.Flow<Progress>
}

enum class ExportFormat { FTBK, JSON, CSV, XLSX, PDF, OFX, QIF, FIREFLY_CSV }

data class ExportOptions(val includeRawMessages: Boolean = false)

interface ExportService {
    fun export(fmt: ExportFormat, opts: ExportOptions): kotlinx.coroutines.flow.Flow<Progress>
}

data class MappingProfile(val id: String, val name: String)

data class ImportPreview(val newCount: Int, val duplicateCount: Int, val reviewCount: Int)

data class ImportSource(val name: String)

interface ImportService {
    fun dryRun(src: ImportSource, profile: MappingProfile): ImportPreview
    fun commit(preview: ImportPreview): Id
    fun undo(batch: Id)
}

interface LedgerRepository {
    fun observeTransactions(): kotlinx.coroutines.flow.Flow<List<Transaction>>
    fun observeAccounts(): kotlinx.coroutines.flow.Flow<List<Account>>
    fun observeReviewItems(): kotlinx.coroutines.flow.Flow<List<ReviewItem>>
}
