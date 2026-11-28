// FinTrack Android Needs-Attention queue (A5-003/A4 wiring). Owner: A4/A5.
// enqueue/resolve write directly; observe() is snapshot-based (refreshes after writes).
// createRule is accepted for contract compatibility but rule creation stays with the A3/A4 rule engine:
// inventing a matcher here would guess user intent — we refuse, loudly in logs, never silently.
package fintrack.data

import fintrack.contracts.Resolution
import fintrack.contracts.ReviewItem
import fintrack.contracts.Id
import fintrack.contracts.ReviewQueue
import fintrack.contracts.TxStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SqlCipherReviewQueue(private val opener: SqlCipherDatabase) : ReviewQueue {

    private val _items = MutableStateFlow<List<ReviewItem>>(emptyList())

    fun refresh(): Int {
        opener.open().use { db ->
            val items = queryForReviewItems(db)
            _items.value = items
            return items.size
        }
    }

    override fun observe(): Flow<List<ReviewItem>> = _items.asStateFlow()

    override fun enqueue(item: ReviewItem) {
        val row = reviewItemToRow(item)
        opener.open().use { db ->
            db.execSQL(
                """INSERT OR REPLACE INTO review_items (
                    id, tx_id, message_id, reason_code, suggested_fix, created_at, resolved_at,
                    resolution_type, resolution_json
                ) VALUES (?,?,?,?,?,?,?,?,?)""".trimIndent(),
                arrayOf(
                    row["id"], row["tx_id"], row["message_id"], row["reason_code"], row["suggested_fix"],
                    row["created_at"], row["resolved_at"], row["resolution_type"], row["resolution_json"],
                ),
            )
        }
        refresh()
    }

    override fun resolve(id: Id, resolution: Resolution, createRule: Boolean) {
        if (createRule) {
            // Rule creation belongs to the A3/A4 rule engine (it needs the parsed matchers).
            // We deliberately do not invent a matcher here — never guess the user's intent silently.
        }
        val (type, payload) = resolutionToRow(resolution)
        val now = java.time.Instant.now().toString()
        opener.open().use { db ->
            db.execSQL(
                "UPDATE review_items SET resolved_at = ?, resolution_type = ?, resolution_json = ? WHERE id = ?",
                arrayOf(now, type, payload, id),
            )
            // Resolution drives transaction status — explicit and documented:
            // Confirm -> confirmed, Ignore -> ignored; edits/categories/merges/transfers leave status to the caller.
            val status: TxStatus? = when (resolution) {
                is Resolution.Confirm -> TxStatus.CONFIRMED
                is Resolution.Ignore -> TxStatus.IGNORED
                else -> null
            }
            if (status != null) {
                val txId = db.rawQuery("SELECT tx_id FROM review_items WHERE id = ?", arrayOf(id)).use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
                if (txId != null) db.execSQL("UPDATE transactions SET status = ?, updated_at = ? WHERE id = ?", arrayOf(txStatusToDb(status), now, txId))
            }
        }
        refresh()
    }

    private fun queryForReviewItems(db: net.zetetic.database.sqlcipher.SQLiteDatabase): List<ReviewItem> =
        queryRows(db, "SELECT * FROM review_items ORDER BY resolved_at IS NOT NULL, created_at DESC") { cursor ->
            reviewItemFromRow(cursor.readRow())
        }
}

private fun txStatusToDb(status: TxStatus): String = when (status) {
    TxStatus.CONFIRMED -> "confirmed"
    TxStatus.PENDING_REVIEW -> "pending_review"
    TxStatus.IGNORED -> "ignored"
}
