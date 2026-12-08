package com.softwarica.splitstay.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a shared expense row from the `expense` table.
 */
@Serializable
data class Expense(
    val id: String = "",
    @SerialName("household_id") val householdId: String = "",
    @SerialName("paid_by") val paidBy: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    @SerialName("created_at") val createdAt: String = "",
    val version: Int = 1
)

/**
 * Represents a participant split row from the `expense_split` table.
 */
@Serializable
data class ExpenseSplit(
    @SerialName("expense_id") val expenseId: String = "",
    @SerialName("user_id") val userId: String = "",
    val share: Double = 0.0
)

/**
 * Expense item enriched with the resolved payer display name for history display.
 */
data class ExpenseHistoryItem(
    val id: String,
    val householdId: String,
    val paidBy: String,
    val payerName: String,
    val title: String,
    val amount: Double,
    val createdAt: String
)

/**
 * Result of loading a single page of household expense history.
 */
data class ExpensePageResult(
    val items: List<ExpenseHistoryItem>,
    val hasMore: Boolean,
    val nextOffset: Int
)

/**
 * Expense header, selected split participants, and household members needed to edit an expense.
 */
data class ExpenseForEdit(
    val expense: Expense,
    val participantUserIds: List<String>,
    val members: List<HouseholdMember>,
    val householdName: String = ""
)
