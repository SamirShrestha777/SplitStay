package com.softwarica.splitstay.viewmodel.budget

const val MAX_BUDGET_AMOUNT = 99_999_999.0

private val AMOUNT_PATTERN = Regex("""\d+(\.\d{1,2})?""")

fun validateBudgetAmount(raw: String): Pair<Double?, String?> {
    val t = raw.trim().replace(",", "")
    if (t.isEmpty()) return null to "Enter a budget amount"
    if (!AMOUNT_PATTERN.matches(t)) return null to "Use numbers only, with up to 2 decimal places"
    val v = t.toDouble()
    if (v <= 0.0) return null to "Amount must be greater than 0"
    if (v > MAX_BUDGET_AMOUNT) return null to "Amount is too large"
    return v to null
}