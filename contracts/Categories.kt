// FinTrack Contracts v1 — Default category taxonomy (PLAN §8). Owner: A0.
// IDs are stable strings so backups and rules survive restores.

package fintrack.contracts

object DefaultCategories {
    val ALL: List<Category> = listOf(
        // Expenses
        Category("cat-groceries", "Groceries", kind = CategoryKind.EXPENSE),
        Category("cat-dining", "Dining", kind = CategoryKind.EXPENSE),
        Category("cat-fuel", "Fuel", kind = CategoryKind.EXPENSE),
        Category("cat-rent", "Rent", kind = CategoryKind.EXPENSE),
        Category("cat-utilities", "Utilities", kind = CategoryKind.EXPENSE),
        Category("cat-utilities-electricity", "Electricity", parentId = "cat-utilities", kind = CategoryKind.EXPENSE),
        Category("cat-utilities-gas", "Gas", parentId = "cat-utilities", kind = CategoryKind.EXPENSE),
        Category("cat-utilities-water", "Water", parentId = "cat-utilities", kind = CategoryKind.EXPENSE),
        Category("cat-mobile-dth-internet", "Mobile / DTH / Internet", kind = CategoryKind.EXPENSE),
        Category("cat-emi-loan", "EMI / Loan", kind = CategoryKind.EXPENSE),
        Category("cat-insurance", "Insurance", kind = CategoryKind.EXPENSE),
        Category("cat-medical", "Medical", kind = CategoryKind.EXPENSE),
        Category("cat-education", "Education", kind = CategoryKind.EXPENSE),
        Category("cat-travel", "Travel", kind = CategoryKind.EXPENSE),
        Category("cat-shopping", "Shopping", kind = CategoryKind.EXPENSE),
        Category("cat-subscriptions", "Subscriptions", kind = CategoryKind.EXPENSE),
        Category("cat-investments", "Investments", kind = CategoryKind.EXPENSE),
        Category("cat-donations", "Donations", kind = CategoryKind.EXPENSE),
        Category("cat-cash-withdrawal", "Cash Withdrawal", kind = CategoryKind.EXPENSE),
        // Income
        Category("cat-salary", "Salary", kind = CategoryKind.INCOME),
        Category("cat-refund", "Refund", kind = CategoryKind.INCOME),
        // Transfers
        Category("cat-transfer", "Transfer", kind = CategoryKind.TRANSFER),
    )

    fun byId(id: String): Category? = ALL.firstOrNull { it.id == id }
}
