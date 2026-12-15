package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.ExpenseDetail
import com.softwarica.splitstay.model.ExpenseForEdit
import com.softwarica.splitstay.model.ExpensePageResult
import com.softwarica.splitstay.model.HouseholdDetails
import java.math.BigDecimal

interface ExpenseRepository {

    fun currentUserId(): String?

    suspend fun getExpenseHistoryPage(
        householdId: String,
        offset: Int = 0,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<ExpensePageResult>


    suspend fun getHouseholdDetails(householdId: String): Result<HouseholdDetails>

    suspend fun getExpenseDetail(
        householdId: String,
        expenseId: String
    ): Result<ExpenseDetail>


    suspend fun addExpense(
        householdId: String,
        title: String,
        amount: BigDecimal,
        participantUserIds: List<String>
    ): Result<String>

    suspend fun getExpenseForEdit(
        householdId: String,
        expenseId: String
    ): Result<ExpenseForEdit>


    suspend fun editExpense(
        householdId: String,
        expenseId: String,
        title: String,
        amount: BigDecimal,
        participantUserIds: List<String>,
        expectedVersion: Int
    ): Result<Int>

    suspend fun deleteExpense(
        householdId: String,
        expenseId: String
    ): Result<Unit>

    companion object {
        const val DEFAULT_PAGE_SIZE = 30
    }
}