package com.softwarica.splitstay.model

import java.time.YearMonth

/**
 * Monthly household budget summary returned by `get_household_budget_summary`.
 */
data class BudgetSummary(
    val month: YearMonth,
    val amountLimit: Double?,
    val spent: Double
) {
    val hasBudget: Boolean
        get() = amountLimit != null

    val remaining: Double
        get() {
            val limit = amountLimit ?: return 0.0
            return limit - spent
        }

    val progress: Float
        get() {
            val limit = amountLimit ?: return 0f
            if (limit <= 0.0) {
                return if (spent > 0.0) 1f else 0f
            }
            return (spent / limit).toFloat().coerceIn(0f, 1f)
        }

    val isOverBudget: Boolean
        get() {
            val limit = amountLimit ?: return false
            return spent > limit
        }

    val overAmount: Double
        get() {
            val limit = amountLimit ?: return 0.0
            return (spent - limit).coerceAtLeast(0.0)
        }
}
