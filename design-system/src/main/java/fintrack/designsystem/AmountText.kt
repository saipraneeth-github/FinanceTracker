// FinTrack design system — accessible amount component (A6-001). Owner: A6.
package fintrack.designsystem

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.TextView

/**
 * Amount line with a mandatory sign and icon. Color is supplementary only.
 * Callers must provide a non-negative [amountMinor]; direction carries debit/credit semantics.
 */
class AmountText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val icon = ImageView(context)
    private val label = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(48)
        setPadding(dp(8), dp(4), dp(8), dp(4))
        icon.layoutParams = LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(8) }
        label.setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        label.textSize = 18f
        label.includeFontPadding = false
        addView(icon)
        addView(label)
        isFocusable = true
        isClickable = false
    }

    fun setAmount(minor: Long, currency: String = "INR", direction: AmountDirection = AmountDirection.NEUTRAL) {
        val formatted = AmountFormatter.format(minor, currency, direction)
        label.text = formatted.text
        contentDescription = formatted.contentDescription
        icon.setImageResource(when (formatted.iconName) {
            AmountSemantics.DEBIT_ICON -> R.drawable.ic_amount_debit
            AmountSemantics.CREDIT_ICON -> R.drawable.ic_amount_credit
            else -> R.drawable.ic_amount_neutral
        })
        icon.contentDescription = null // announced via the row's contentDescription
        val color = when (direction) {
            AmountDirection.DEBIT -> resources.getColor(R.color.amount_debit, context.theme)
            AmountDirection.CREDIT -> resources.getColor(R.color.amount_credit, context.theme)
            AmountDirection.NEUTRAL -> resources.getColor(R.color.amount_neutral, context.theme)
        }
        label.setTextColor(color)
        icon.setColorFilter(color)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
