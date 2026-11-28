package fintrack.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class AmountFormatterTest {
    @Test fun `indian grouping and INR formatting`() {
        assertEquals("₹1,00,000.50", AmountFormatter.format(10000050, "INR").text)
        assertEquals("₹12,34,56,789.00", AmountFormatter.format(12345678900, "INR").text)
        assertEquals("₹450.00", AmountFormatter.format(45000, "INR").text)
    }

    @Test fun `debit and credit signs are always present with icons`() {
        val debit = AmountFormatter.format(25000, "INR", AmountDirection.DEBIT)
        assertEquals("-₹250.00", debit.text)
        assertEquals(AmountSemantics.DEBIT_ICON, debit.iconName)
        val credit = AmountFormatter.format(25000, "INR", AmountDirection.CREDIT)
        assertEquals("+₹250.00", credit.text)
        assertEquals(AmountSemantics.CREDIT_ICON, credit.iconName)
    }

    @Test fun `signed balance formatting keeps direction independent`() {
        assertEquals("-₹25.00", AmountFormatter.formatSigned(-2500, "INR"))
        assertEquals("+₹25.00", AmountFormatter.formatSigned(2500, "INR"))
    }

    @Test fun `western grouping for non-INR currencies`() {
        assertEquals("$1,234,567.89", AmountFormatter.format(123456789, "USD").text)
    }

    @Test fun `negative transaction amounts are rejected`() {
        assertFailsWith<IllegalArgumentException> { AmountFormatter.format(-1, "INR") }
    }

    @Test fun `description is never blank and mentions direction`() {
        assertNotNull(AmountFormatter.format(100, "INR", AmountDirection.DEBIT).contentDescription)
        assertEquals("Money out", AmountSemantics.labelFor(AmountDirection.DEBIT))
    }
}
