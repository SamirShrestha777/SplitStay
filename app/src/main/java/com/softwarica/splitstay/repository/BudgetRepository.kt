package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.BudgetSummary
import java.time.YearMonth

sealed class BudgetError : Exception() {
    data object Network : BudgetError()
    data object NotMember : BudgetError()
    data object NotOwner : BudgetError()
    data object PermissionDenied : BudgetError()
    data object AlreadyExists : BudgetError()
    data object InvalidAmount : BudgetError()
    data object NotFound : BudgetError()
    data object Unknown : BudgetError()
}

interface BudgetRepository {
    suspend fun getMonthSummary(householdId: String, month: YearMonth): Result<BudgetSummary>
    suspend fun createBudget(householdId: String, month: YearMonth, amountLimit: Double): Result<Unit>
    suspend fun updateBudget(householdId: String, month: YearMonth, amountLimit: Double): Result<Unit>
    suspend fun deleteBudget(householdId: String, month: YearMonth): Result<Unit>
}