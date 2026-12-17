package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.BudgetSummary
import java.time.YearMonth

/**
 * Typed error cases for household monthly budget queries.
 */
sealed class BudgetError : Exception() {
    data object Network : BudgetError()
    data object NotMember : BudgetError()
    data object PermissionDenied : BudgetError()
    data object Unknown : BudgetError()
}

interface BudgetRepository {
    suspend fun getMonthSummary(
        householdId: String,
        month: YearMonth
    ): Result<BudgetSummary>
}
