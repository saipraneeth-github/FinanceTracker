// FinTrack Android repository (A5-003 phase 1). Owner: A5.
// Snapshot-based observe(): screens read a Flow that refreshes after writes through this repository.
// No background invalidation and no cross-process sync (single-process app, no network) — by design.
// All crypto stays inside SQLCipher/Keystore; queries are parameterized.
package fintrack.data

import fintrack.contracts.Account
import fintrack.contracts.LedgerRepository
import fintrack.contracts.ReviewItem
import fintrack.contracts.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SQLCipher-backed [LedgerRepository].
 *
 * Contract guarantees wanted by screens:
 * - `observeTransactions()` emits after every [refresh] (call after writes, or from app start).
 * - Reads never block the caller longer than one indexed query pass.
 * - Writes are upserts keyed by id; FK violations surface as SQLiteConstraintException (loud, never silent).
 */
class SqlCipherLedgerRepository(private val opener: SqlCipherDatabase) : LedgerRepository {

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    private val _reviewItems = MutableStateFlow<List<ReviewItem>>(emptyList())

    /** Load current snapshots. Returns counts for diagnostics; throws on unreadable DB (loud failure). */
    fun refresh(): Triple<Int, Int, Int> {
        opener.open().use { db ->
            val transactions = queryRows(db, "SELECT * FROM transactions ORDER BY occurred_at DESC, id DESC") { cursor ->
                transactionFromRow(cursor.readRow())
            }
            val accounts = queryRows(db, "SELECT * FROM accounts ORDER BY archived ASC, name ASC") { cursor ->
                accountFromRow(cursor.readRow())
            }
            val reviewItems = queryRows(db, "SELECT * FROM review_items ORDER BY resolved_at IS NOT NULL, created_at DESC") { cursor ->
                reviewItemFromRow(cursor.readRow())
            }
            _transactions.value = transactions
            _accounts.value = accounts
            _reviewItems.value = reviewItems
            return Triple(transactions.size, accounts.size, reviewItems.size)
        }
    }

    override fun observeTransactions(): Flow<List<Transaction>> = _transactions.asStateFlow()
    override fun observeAccounts(): Flow<List<Account>> = _accounts.asStateFlow()
    override fun observeReviewItems(): Flow<List<ReviewItem>> = _reviewItems.asStateFlow()

    /** Insert or replace a transaction by id. Creates created_at/updated_at if absent. Refreshes snapshots. */
    fun upsertTransaction(tx: Transaction, nowIso: String = java.time.Instant.now().toString()) {
        val row = transactionToRow(tx, createdAt = nowIso, updatedAt = nowIso)
        opener.open().use { db ->
            db.execSQL(
                """INSERT OR REPLACE INTO transactions (
                    id, account_id, direction, amount_minor, currency, occurred_at, occurred_tz,
                    merchant_id, raw_merchant, category_id, note, balance_after_minor, ref_id,
                    status, source, source_message_id, template_id, import_batch_id,
                    confidence_parse, confidence_category, explanation, linked_tx_id, is_transfer,
                    tags_json, created_at, updated_at
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""".trimIndent(),
                txRowValues(row),
            )
        }
        refresh()
    }

    /** Insert or replace an account by id. Refreshes snapshots. */
    fun upsertAccount(account: Account, nowIso: String = java.time.Instant.now().toString()) {
        val row = accountToRow(account, updatedAt = nowIso)
        opener.open().use { db ->
            db.execSQL(
                """INSERT OR REPLACE INTO accounts (
                    id, name, type, institution, last4, currency, opening_balance_minor, archived, updated_at
                ) VALUES (?,?,?,?,?,?,?,?,?)""".trimIndent(),
                arrayOf(
                    row["id"], row["name"], row["type"], row["institution"], row["last4"],
                    row["currency"], row["opening_balance_minor"], row["archived"], row["updated_at"],
                ),
            )
        }
        refresh()
    }

    private fun txRowValues(row: Row): Array<Any?> = arrayOf(
        row["id"], row["account_id"], row["direction"], row["amount_minor"], row["currency"],
        row["occurred_at"], row["occurred_tz"], row["merchant_id"], row["raw_merchant"],
        row["category_id"], row["note"], row["balance_after_minor"], row["ref_id"],
        row["status"], row["source"], row["source_message_id"], row["template_id"], row["import_batch_id"],
        row["confidence_parse"], row["confidence_category"], row["explanation"], row["linked_tx_id"],
        row["is_transfer"], row["tags_json"], row["created_at"], row["updated_at"],
    )
}

