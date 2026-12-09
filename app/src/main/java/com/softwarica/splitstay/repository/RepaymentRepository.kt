package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment

interface RepaymentRepository {
    val currentUserId: String?

    suspend fun getCurrentUserName(): Result<String>
    suspend fun getHouseholdName(householdId: String): Result<String>
    suspend fun getPendingRepayments(householdId: String): Result<List<Repayment>>

    suspend fun markPaid(householdId: String, repaymentId: String): Result<Unit>
    suspend fun remind(householdId: String, repaymentId: String): Result<Unit>
    suspend fun approvePayment(repaymentId: String): Result<Unit>
    suspend fun declinePayment(repaymentId: String): Result<Unit>
    suspend fun getNotifications(): Result<List<AppNotification>>
    suspend fun markNotificationsRead(): Result<Unit>
}