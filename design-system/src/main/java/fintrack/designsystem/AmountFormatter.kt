// FinTrack design system — amount formatting (A6-001). Owner: A6.
// Money is integer minor units. Sign and icon always accompany color; never color alone (CONTRIBUTING §9).
package fintrack.designsystem

enum class AmountDirection { DEBIT, CREDIT, NEUTRAL }

data class FormattedAmount(
    val text: String,
    val sign: String,
    val iconName: String?,
    val contentDescription: String,
    val direction: AmountDirection,
)

object AmountSemantics {
    const val DEBIT_ICON = "ic_amount_debit"
    const val CREDIT_ICON = "ic_amount_credit"
    const val NEUTRAL_ICON = "ic_amount_neutral"

    fun labelFor(direction: AmountDirection): String = when (direction) {
        AmountDirection.DEBIT -> "Money out"
        AmountDirection.CREDIT -> "Money in"
        AmountDirection.NEUTRAL -> "Amount"
    }
}

object AmountFormatter {
    fun format(minor: Long, currency: String = "INR", direction: AmountDirection = AmountDirection.NEUTRAL): FormattedAmount {
        require(minor >= 0) { "amountMinor must be non-negative; direction carries the sign" }
        val major = minor / 100
        val fraction = (minor % 100).toString().padStart(2, '0')
        val grouped = group(major.toString(), useIndianGrouping = currency == "INR")
        val symbol = symbolFor(currency)
        val sign = when (direction) {
            AmountDirection.DEBIT -> "-"
            AmountDirection.CREDIT -> "+"
            AmountDirection.NEUTRAL -> ""
        }
        val isKnownSymbol = currency.uppercase() in setOf("INR", "USD", "EUR", "GBP")
        val separator = if (isKnownSymbol) "" else " "
        val text = if (currency == "INR") "$sign₹$grouped.$fraction" else "$sign$symbol$separator$grouped.$fraction"
        val icon = when (direction) {
            AmountDirection.DEBIT -> AmountSemantics.DEBIT_ICON
            AmountDirection.CREDIT -> AmountSemantics.CREDIT_ICON
            AmountDirection.NEUTRAL -> AmountSemantics.NEUTRAL_ICON
        }
        val description = "${AmountSemantics.labelFor(direction)} ${currency} $grouped point $fraction"
        return FormattedAmount(text = text, sign = sign, iconName = icon, contentDescription = description, direction = direction)
    }

    /** Signed formatting for balances, where the backend value may be negative. */
    fun formatSigned(minor: Long, currency: String = "INR"): String {
        return if (minor < 0) {
            "-" + format(-minor, currency, AmountDirection.NEUTRAL).text
        } else {
            "+" + format(minor, currency, AmountDirection.NEUTRAL).text
        }
    }

    fun group(wholeDigits: String, useIndianGrouping: Boolean): String {
        require(wholeDigits.all { it.isDigit() }) { "wholeDigits must contain only digits" }
        if (wholeDigits.length <= 3) return wholeDigits
        val last3 = wholeDigits.takeLast(3)
        var rest = wholeDigits.dropLast(3)
        val groupSize = if (useIndianGrouping) 2 else 3
        val groups = mutableListOf<String>()
        while (rest.length > groupSize) {
            groups.add(0, rest.takeLast(groupSize))
            rest = rest.dropLast(groupSize)
        }
        groups.add(0, rest)
        return (groups + last3).joinToString(",")
    }

    private fun symbolFor(currency: String): String = when (currency.uppercase()) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> currency.uppercase()
    }
}
