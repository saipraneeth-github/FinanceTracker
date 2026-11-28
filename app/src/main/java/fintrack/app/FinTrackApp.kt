// FinTrack application graph (A6-002). Owner: A6. Constructor wiring kept explicit until Hilt is approved by A9.
package fintrack.app

import android.app.Application
import fintrack.contracts.Account
import fintrack.contracts.AccountType
import fintrack.contracts.Confidence
import fintrack.contracts.DefaultCategories
import fintrack.contracts.Direction
import fintrack.contracts.FakeReviewQueue
import fintrack.contracts.ReviewItem
import fintrack.contracts.ReasonCode
import fintrack.contracts.Transaction
import fintrack.contracts.TxSource
import fintrack.contracts.TxStatus
import kotlinx.datetime.Instant

class FinTrackApp : Application() {
    lateinit var graph: DemoGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = DemoGraph()
    }
}

/**
 * M0/M1 demo wiring: contract fakes and synthetic records only.
 * Replaced by :modules:data once SQLCipher repositories exist (A5-003); the contracts stay the same.
 */
class DemoGraph {
    private val demoInstant = Instant.fromEpochMilliseconds(1_794_000_000_000L) // 2026-11-27-ish, synthetic

    val accounts = listOf(
        Account(id = "acct-bank-1", name = "Example Bank ••1234", type = AccountType.BANK, institution = "Example Bank", last4 = "1234"),
        Account(id = "acct-card-1", name = "Example Card ••5678", type = AccountType.CARD, institution = "Example Card", last4 = "5678"),
    )

    val transactions = listOf(
        Transaction(
            id = "tx-demo-1", accountId = "acct-bank-1", direction = Direction.CREDIT,
            amountMinor = 8_500_000, occurredAt = demoInstant, rawMerchant = "ACME PAYROLL",
            categoryId = "cat-salary", status = TxStatus.CONFIRMED, source = TxSource.SMS,
            confidence = Confidence(1.0, 1.0), explanation = "Synthetic demo transaction",
        ),
        Transaction(
            id = "tx-demo-2", accountId = "acct-bank-1", direction = Direction.DEBIT,
            amountMinor = 249_999, occurredAt = demoInstant, rawMerchant = "FRESHMART STORE",
            categoryId = "cat-groceries", status = TxStatus.CONFIRMED, source = TxSource.SMS,
            confidence = Confidence(1.0, 1.0), explanation = "Synthetic demo transaction",
        ),
        Transaction(
            id = "tx-demo-3", accountId = "acct-bank-1", direction = Direction.DEBIT,
            amountMinor = 64_000, occurredAt = demoInstant, rawMerchant = "SPICY KITCHEN",
            categoryId = "cat-dining", status = TxStatus.CONFIRMED, source = TxSource.SMS,
            confidence = Confidence(1.0, 1.0), explanation = "Synthetic demo transaction",
        ),
        Transaction(
            id = "tx-demo-4", accountId = "acct-card-1", direction = Direction.DEBIT,
            amountMinor = 105_000, occurredAt = demoInstant, rawMerchant = "FUELPOINT PETROLEUM",
            categoryId = "cat-fuel", status = TxStatus.CONFIRMED, source = TxSource.SMS,
            confidence = Confidence(1.0, 1.0), explanation = "Synthetic demo transaction",
        ),
        Transaction(
            id = "tx-demo-5", accountId = "acct-bank-1", direction = Direction.DEBIT,
            amountMinor = 187_500, occurredAt = demoInstant, rawMerchant = "EXAMPLE ELECTRIC UTILITY",
            categoryId = "cat-utilities-electricity", status = TxStatus.CONFIRMED, source = TxSource.SMS,
            confidence = Confidence(1.0, 1.0), explanation = "Synthetic demo transaction",
        ),
    )

    private val demoReviewItem = ReviewItem(
        id = "review-demo-1", txId = "tx-demo-unparsed", reasonCode = ReasonCode.UNPARSED_FINANCIAL,
        suggestedFix = "Check the amount and account", createdAt = demoInstant,
    )

    val reviewQueue = FakeReviewQueue().also { queue -> queue.enqueue(demoReviewItem) }
    val needsAttentionCount: Int = 1

    fun monthSummary(): MonthSummary {
        val income = transactions.filter { it.direction == Direction.CREDIT }.sumOf { it.amountMinor }
        val expenses = transactions.filter { it.direction == Direction.DEBIT }.sumOf { it.amountMinor }
        return MonthSummary(incomeMinor = income, expensesMinor = expenses, netMinor = income - expenses)
    }

    fun categoryName(id: String?): String = id?.let { DefaultCategories.byId(it)?.name } ?: "Uncategorized"

    data class MonthSummary(val incomeMinor: Long, val expensesMinor: Long, val netMinor: Long)
}
