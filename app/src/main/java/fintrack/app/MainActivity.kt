// FinTrack app shell (A6-002). Owner: A6. Plain-view navigation shell on contract fakes; no Compose yet.
package fintrack.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import fintrack.contracts.Direction
import fintrack.contracts.ReasonCode
import fintrack.contracts.plainLabel
import fintrack.designsystem.AmountDirection
import fintrack.designsystem.AmountFormatter
import fintrack.designsystem.AmountText

class MainActivity : Activity() {
    private lateinit var graph: DemoGraph
    private lateinit var content: LinearLayout
    private var currentTab: Tab = Tab.HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildShell())
        graph = (application as FinTrackApp).graph
        render(currentTab)
    }

    private fun buildShell(): View {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(fintrack.designsystem.R.color.fintrack_surface, theme))
            fitsSystemWindows = true
        }
        val header = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
            setPadding(dp(16), dp(20), dp(16), dp(8))
            contentDescription = getString(R.string.app_name_desc)
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), 0, dp(8), dp(8))
        }
        Tab.entries.forEach { tab ->
            tabs.addView(Button(this).apply {
                text = getString(tab.label)
                minHeight = dp(48)
                isAllCaps = false
                setOnClickListener { currentTab = tab; render(tab) }
                setBackgroundResource(android.R.drawable.list_selector_background)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            })
        }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(32))
        }
        scroll.addView(content)
        outer.addView(header)
        outer.addView(tabs)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return outer
    }

    private fun render(tab: Tab) {
        content.removeAllViews()
        when (tab) {
            Tab.HOME -> renderHome()
            Tab.TRANSACTIONS -> renderTransactions()
            Tab.REVIEW -> renderReview()
            Tab.SETTINGS -> renderSettings()
        }
    }

    private fun renderHome() {
        val summary = graph.monthSummary()
        content.addView(sectionTitle(R.string.home_month_summary))
        content.addView(amountLine(R.string.home_income, summary.incomeMinor, AmountDirection.CREDIT))
        content.addView(amountLine(R.string.home_expenses, summary.expensesMinor, AmountDirection.DEBIT))
        content.addView(amountLine(R.string.home_net, summary.netMinor, if (summary.netMinor >= 0) AmountDirection.CREDIT else AmountDirection.DEBIT))
        content.addView(spacer())
        content.addView(Button(this).apply {
            text = getString(R.string.home_needs_attention_count, graph.needsAttentionCount)
            minHeight = dp(48)
            contentDescription = getString(R.string.home_needs_attention_desc, graph.needsAttentionCount)
            setOnClickListener { currentTab = Tab.REVIEW; render(Tab.REVIEW) }
        })
        content.addView(body(R.string.home_privacy_note))
    }

    private fun renderTransactions() {
        content.addView(sectionTitle(R.string.transactions_title))
        graph.transactions.forEach { tx ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            left.addView(TextView(this).apply {
                text = tx.rawMerchant ?: getString(R.string.transactions_unknown_merchant)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
                textSize = 16f
            })
            left.addView(TextView(this).apply {
                text = getString(R.string.transactions_category, graph.categoryName(tx.categoryId))
                textSize = 13f
                setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_secondary, theme))
            })
            row.addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(AmountText(this).apply {
                setAmount(tx.amountMinor, tx.currency, if (tx.direction == Direction.DEBIT) AmountDirection.DEBIT else AmountDirection.CREDIT)
            })
            content.addView(row)
            content.addView(divider())
        }
        content.addView(body(R.string.transactions_synthetic_note))
    }

    private fun renderReview() {
        content.addView(sectionTitle(R.string.home_needs_attention))
        content.addView(body(ReasonCode.UNPARSED_FINANCIAL.plainLabel()))
        content.addView(body(R.string.review_demo_item))
        content.addView(spacer())
        content.addView(body(R.string.review_note))
    }

    private fun renderSettings() {
        content.addView(sectionTitle(R.string.settings_title))
        content.addView(body(R.string.settings_app_lock))
        content.addView(body(R.string.settings_hide_balances))
        content.addView(body(R.string.settings_delete_all))
        content.addView(body(R.string.settings_no_internet))
        content.addView(body(R.string.settings_demo_data))
    }

    private fun amountLine(labelRes: Int, minor: Long, direction: AmountDirection): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        row.addView(TextView(this).apply {
            text = getString(labelRes)
            textSize = 16f
            setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(AmountText(this).apply { setAmount(kotlin.math.abs(minor), "INR", direction) })
        return row
    }

    private fun sectionTitle(res: Int): TextView = TextView(this).apply {
        text = getString(res)
        textSize = 20f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun body(res: Int): TextView = TextView(this).apply {
        text = getString(res)
        textSize = 15f
        setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
        setPadding(0, dp(6), 0, dp(6))
        contentDescription = text
    }

    private fun body(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(resources.getColor(fintrack.designsystem.R.color.fintrack_on_surface, theme))
        setPadding(0, dp(6), 0, dp(6))
        contentDescription = text
    }

    private fun divider(): View = View(this).apply {
        setBackgroundColor(resources.getColor(fintrack.designsystem.R.color.fintrack_surface_variant, theme))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1)
    }

    private fun spacer(): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(12))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private enum class Tab(val label: Int) {
        HOME(R.string.tab_home),
        TRANSACTIONS(R.string.tab_transactions),
        REVIEW(R.string.tab_needs_attention),
        SETTINGS(R.string.tab_settings),
    }
}
