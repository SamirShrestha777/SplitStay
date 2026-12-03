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
    @SerialName("created_at") val createdAt: String = ""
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
