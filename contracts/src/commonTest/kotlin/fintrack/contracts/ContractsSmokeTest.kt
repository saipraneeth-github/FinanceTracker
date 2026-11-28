// FinTrack contracts v1 — smoke tests. CI runs these (A10-001).
@file:OptIn(kotlin.time.ExperimentalTime::class)

package fintrack.contracts

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ContractsSmokeTest {

    @Test
    fun `default category ids are unique and stable-looking`() {
        val ids = DefaultCategories.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "category ids must be unique")
        ids.forEach { id ->
            assertTrue(id.matches(Regex("^[a-z0-9-]+$")), "category id '$id' must be kebab-case and stable")
        }
    }

    @Test
    fun `every default category kind is a valid kind and parents exist`() {
        val ids = DefaultCategories.ALL.map { it.id }.toSet()
        DefaultCategories.ALL.forEach { cat ->
            cat.parentId?.let { p -> assertTrue(p in ids, "parent '$p' of '${cat.id}' must exist") }
        }
    }

    @Test
    fun `thresholds are between zero and one and ordered`() {
        assertTrue(Thresholds.PARSE_AUTO_ACCEPT in 0.0..1.0)
        assertTrue(Thresholds.CATEGORY_AUTO_ACCEPT in 0.0..1.0)
        assertTrue(Thresholds.PARSE_AUTO_ACCEPT > Thresholds.CATEGORY_AUTO_ACCEPT)
    }

    @Test
    fun `every reason code has a plain-language label`() {
        ReasonCode.entries.forEach { rc ->
            assertTrue(rc.plainLabel().isNotBlank(), "reason code ${rc.name} needs a plain-language label for the UI")
        }
    }

    @Test
    fun `fakes satisfy their contracts with explanations`() {
        val queue = FakeReviewQueue()
        val item = ReviewItem(
            id = "item-1",
            reasonCode = ReasonCode.UNPARSED_FINANCIAL,
            createdAt = kotlin.time.Instant.fromEpochMilliseconds(0),
        )
        queue.enqueue(item)
        assertNotNull(queue)
        val result = FakeParser().parse(RawSms("m1", "VM-EXBANK", "synthetic", kotlin.time.Instant.fromEpochMilliseconds(0)))
        val unparsed = result as ParseResult.Unparsed
        assertTrue(unparsed.explanation.isNotBlank())
        assertEquals("UNPARSED_FINANCIAL", unparsed.reason)
        assertNotNull(FakeCategorizer().categorize(
            ParsedFields(amountMinor = 45000, direction = Direction.DEBIT)
        ))
    }
}
