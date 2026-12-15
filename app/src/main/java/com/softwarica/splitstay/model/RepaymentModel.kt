package com.softwarica.splitstay.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class RepaymentStatus { PENDING, AWAITING_APPROVAL, PAID }

@Serializable
data class Repayment(
    val id: String = "",
    @SerialName("household_id") val householdId: String = "",
    @SerialName("expense_id") val expenseId: String? = null,
    val title: String = "",                       // e.g. "March rent"
    @SerialName("from_user_id") val fromUserId: String = "",   // person who owes
    @SerialName("from_name") val fromName: String = "",
    @SerialName("to_user_id") val toUserId: String = "",       // person who is owed
    @SerialName("to_name") val toName: String = "",
    val amount: Double = 0.0,
    val status: RepaymentStatus = RepaymentStatus.PENDING,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("paid_at") val paidAt: Long? = null,
    @SerialName("last_reminded_at") val lastRemindedAt: Long? = null
)