// A5-003 mapping-layer tests (JVM/Android unit). Owner: A5.
// Locks down: integer-minor-units round trips, strict enums, ISO-8601 instants, resolution codec.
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val instant = Instant.parse("2026-11-27T08:30:00Z")

private fun sampleAccount() = Account(
    id = "acct-1", name = "Example Bank ••1234", type = AccountType.BANK,
    institution = "Example Bank", last4 = "1234", currency = "INR",
    openingBalanceMinor = 125_000_00, archived = false,
)

private fun sampleTransaction() = Transaction(
    id = "tx-1", accountId = "acct-1", direction = Direction.DEBIT,
    amountMinor = 2_499_99, currency = "INR", occurredAt = instant, occurredTz = "Asia/Kolkata",
    merchantId = "m-1", rawMerchant = "FRESHMART STORE", categoryId = "cat-groceries",
    note = "weekly shop", balanceAfterMinor = 50_000_00, refId = "REF123",
    status = TxStatus.CONFIRMED, source = TxSource.SMS, sourceMessageId = "msg-1",
    templateId = "tpl-1", importBatchId = null,
    confidence = Confidence(0.93, 0.81), explanation = "template matched DEBIT note",
    linkedTxId = null, isTransfer = false, tags = listOf("home", "grocery"),
)

private fun sampleReviewItem(resolution: Resolution? = null) = ReviewItem(
    id = "rev-1", txId = "tx-unparsed-1", messageId = "msg-9",
    reasonCode = ReasonCode.UNPARSED_FINANCIAL,
    suggestedFix = "Check amount and account",
    createdAt = instant,
    resolvedAt = if (resolution == null) null else instant,
    resolution = resolution,
)

class ContractMappersTest {

    @Test
    fun transactionRoundTripPreservesEverything() {
        val tx = sampleTransaction()
        val row = transactionToRow(tx, createdAt = "2026-11-27T08:31:00Z", updatedAt = "2026-11-27T08:31:00Z")
        assertEquals(249_999L, row["amount_minor"])
        assertEquals("debit", row["direction"])
        assertEquals("confirmed", row["status"])
        assertEquals("sms", row["source"])
        assertEquals(0, row["is_transfer"])
        assertEquals("""["home","grocery"]""", row["tags_json"])
        val decoded = transactionFromRow(row)
        assertEquals(tx, decoded)
        assertTrue(decoded.amountMinor is Long)
        assertEquals(listOf("home", "grocery"), decoded.tags)
    }

    @Test
    fun transactionRoundTripWithoutConfidence() {
        val tx = sampleTransaction().copy(confidence = null, tags = emptyList())
        val decoded = transactionFromRow(transactionToRow(tx, "t", "t"))
        assertNull(decoded.confidence)
        assertEquals(emptyList(), decoded.tags)
    }

    @Test
    fun transactionRejectsNegativeAmount() {
        assertFailsWith<RowMappingException> {
            transactionToRow(sampleTransaction().copy(amountMinor = -1), "t", "t")
        }
    }

    @Test
    fun transactionRejectsBadCurrencyLength() {
        assertFailsWith<RowMappingException> {
            transactionToRow(sampleTransaction().copy(currency = "IN"), "t", "t")
        }
    }

    @Test
    fun transactionFromRowRejectsUnknownEnum() {
        val row = transactionToRow(sampleTransaction(), "t", "t").toMutableMap()
        row["direction"] = "sideways"
        assertFailsWith<RowMappingException> { transactionFromRow(row) }
    }

    @Test
    fun transactionFromRowRejectsNonIntegralAmount() {
        val row = transactionToRow(sampleTransaction(), "t", "t").toMutableMap()
        row["amount_minor"] = 1234.56
        assertFailsWith<RowMappingException> { transactionFromRow(row) }
    }

    @Test
    fun transactionFromRowRejectsBadInstant() {
        val row = transactionToRow(sampleTransaction(), "t", "t").toMutableMap()
        row["occurred_at"] = "yesterday-ish"
        assertFailsWith<RowMappingException> { transactionFromRow(row) }
    }

    @Test
    fun accountRoundTripPreservesValues() {
        val account = sampleAccount()
        val row = accountToRow(account, updatedAt = "2026-11-27T08:31:00Z")
        assertEquals("bank", row["type"])
        assertEquals(0, row["archived"])
        val decoded = accountFromRow(row)
        assertEquals(account, decoded)
    }

    @Test
    fun accountRejectsBadLast4() {
        assertFailsWith<RowMappingException> {
            accountToRow(sampleAccount().copy(last4 = "12a4"), updatedAt = "t")
        }
    }

    @Test
    fun accountFromRowRejectsUnknownType() {
        val row = accountToRow(sampleAccount(), "t").toMutableMap()
        row["type"] = "offshore"
        assertFailsWith<RowMappingException> { accountFromRow(row) }
    }

    @Test
    fun boolColumnsRejectNonBinaryValues() {
        val row = accountToRow(sampleAccount(), "t").toMutableMap()
        row["archived"] = 7
        assertFailsWith<RowMappingException> { accountFromRow(row) }
    }

    @Test
    fun resolutionCodecRoundTrip() {
        val resolutions = listOf(
            Resolution.Confirm("looked right"),
            Resolution.Edit(mapOf("amount" to "2499.00", "category_id" to "cat-dining")),
            Resolution.SetCategory("cat-groceries"),
            Resolution.MarkTransfer("tx-other-1"),
            Resolution.MarkTransfer(null),
            Resolution.Merge("tx-dup-1"),
            Resolution.Ignore("not mine"),
        )
        for (resolution in resolutions) {
            val item = sampleReviewItem(resolution)
            val row = reviewItemToRow(item)
            val decoded = reviewItemFromRow(row)
            assertEquals(resolution, decoded.resolution)
            assertEquals(item.id, decoded.id)
            assertEquals(ReasonCode.UNPARSED_FINANCIAL, decoded.reasonCode)
            assertEquals(item.suggestedFix, decoded.suggestedFix)
        }
    }

    @Test
    fun resolutionCodecRejectsUnknownType() {
        val row = reviewItemToRow(sampleReviewItem(Resolution.Ignore("x"))).toMutableMap()
        row["resolution_type"] = "Teleport"
        assertFailsWith<RowMappingException> { reviewItemFromRow(row) }
    }

    @Test
    fun reviewItemWithoutResolutionHasNullResolution() {
        val decoded = reviewItemFromRow(reviewItemToRow(sampleReviewItem(null)))
        assertNull(decoded.resolution)
        assertNull(decoded.resolvedAt)
    }

    @Test
    fun reviewItemRejectsUnknownReasonCode() {
        val row = reviewItemToRow(sampleReviewItem(null)).toMutableMap()
        row["reason_code"] = "HIT_THE_LOTTERY"
        assertFailsWith<RowMappingException> { reviewItemFromRow(row) }
    }

    @Test
    fun transactionsInstantsRoundTripSortable() {
        val a = transactionToRow(sampleTransaction().copy(occurredAt = Instant.parse("2026-01-01T00:00:00Z")), "t", "t")
        val b = transactionToRow(sampleTransaction().copy(occurredAt = Instant.parse("2026-06-01T00:00:00Z")), "t", "t")
        assertTrue((a["occurred_at"] as String) < (b["occurred_at"] as String))
    }

    @Test
    fun tagsWithUnicodeAndCommasRoundTrip() {
        val tx = sampleTransaction().copy(tags = listOf("किराना", "shop, corner", "plain"))
        val decoded = transactionFromRow(transactionToRow(tx, "t", "t"))
        assertEquals(listOf("किराना", "shop, corner", "plain"), decoded.tags)
    }
}
