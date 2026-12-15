package com.softwarica.splitstay.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object NotificationType {
    const val REMINDER = "REMINDER"
    const val REPAYMENT_REMINDER = "REPAYMENT_REMINDER"
    const val APPROVAL_REQUEST = "PAYMENT_APPROVAL"
    const val PAYMENT_APPROVED = "PAYMENT_APPROVED"
    const val PAYMENT_DECLINED = "PAYMENT_DECLINED"
}

@Serializable
data class AppNotification(
    val id: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("household_id")
    val householdId: String = "",
    @SerialName("repayment_id")
    val repaymentId: String? = null,
    val type: String = "",
    val title: String = "",
    val message: String = "",
    @SerialName("is_read")
    val isRead: Boolean = false,
    @SerialName("created_at")
    val createdAt: String = ""
)
