// FinTrack Contracts v1 — In-memory fakes for every interface (A0-002).
// Every agent builds against these until the real module lands.

@file:OptIn(kotlin.time.ExperimentalTime::class)

package fintrack.contracts

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Instant

class FakeMessageSource(private val messages: List<RawSms> = emptyList()) : MessageSource {
    override fun backfill(since: Instant?): Flow<RawSms> =
        kotlinx.coroutines.flow.flow { messages.forEach { emit(it) } }
    override fun incoming(): Flow<RawSms> = emptyFlow()
}

class FakeMessageFilter(private val result: FilterResult = FilterResult.FINANCIAL) : MessageFilter {
    override fun classify(sms: RawSms): FilterResult = result
}

class FakeParser : Parser {
    override fun parse(sms: RawSms): ParseResult =
        ParseResult.Unparsed("UNPARSED_FINANCIAL", "Fake parser: no template matched")
}

class FakeCategorizer : Categorizer {
    override fun categorize(p: ParsedFields): CategoryResult =
        CategoryResult(null, 0.0, "Fake categorizer: unknown merchant")
}

class FakeRuleEngine : RuleEngine {
    override fun applyRules(tx: Transaction, rules: List<Rule>): RuleResult =
        RuleResult(null, "Fake rule engine: no rule matched")
}

class FakeReconciler : Reconciler {
    override fun reconcile(tx: Transaction, existing: List<Transaction>): ReconcileResult =
        ReconcileResult.Keep("Fake reconciler: no duplicate found")
}

class FakeReviewQueue : ReviewQueue {
    private val items = MutableStateFlow<List<ReviewItem>>(emptyList())
    override fun enqueue(item: ReviewItem) { items.value = items.value + item }
    override fun observe(): Flow<List<ReviewItem>> = items
    override fun resolve(id: Id, resolution: Resolution, createRule: Boolean) {
        items.value = items.value.map { if (it.id == id) it.copy(resolvedAt = Instant.now(), resolution = resolution) else it }
    }
}

class FakeLedgerRepository : LedgerRepository {
    override fun observeTransactions(): Flow<List<Transaction>> = MutableStateFlow(emptyList())
    override fun observeAccounts(): Flow<List<Account>> = MutableStateFlow(emptyList())
    override fun observeReviewItems(): Flow<List<ReviewItem>> = MutableStateFlow(emptyList())
}

class FakeBackupService : BackupService {
    override fun createBackup(opts: BackupOptions): Flow<Progress> = emptyFlow()
    override fun restore(file: Any, cred: Credential, mode: RestoreMode): Flow<Progress> = emptyFlow()
}

class FakeExportService : ExportService {
    override fun export(fmt: ExportFormat, opts: ExportOptions): Flow<Progress> = emptyFlow()
}

class FakeImportService : ImportService {
    override fun dryRun(src: ImportSource, profile: MappingProfile): ImportPreview =
        ImportPreview(0, 0, 0)
    override fun commit(preview: ImportPreview): Id = "fake-batch"
    override fun undo(batch: Id) = Unit
}
