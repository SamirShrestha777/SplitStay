package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment
import java.util.UUID

interface RepaymentRepository {
    val currentUserId: String?

    suspend fun getCurrentUserName(): Result<String>
    suspend fun getHouseholdName(householdId: String): Result<String>
    suspend fun getPendingRepayments(householdId: String): Result<List<Repayment>>

    /** Repayments in this household that the signed-in user sent or received, any status. */
    // Default body keeps existing test fakes for other stories unchanged.
    suspend fun getRepaymentHistory(householdId: String): Result<List<Repayment>> =
        Result.failure(RepaymentError.Unknown)

    suspend fun getRepaymentForEdit(
        householdId: String,
        repaymentId: String
    ): Result<Repayment>

    suspend fun editPendingRepayment(
        householdId: String,
        repaymentId: String,
        title: String,
        amount: Double,
        expectedVersion: Int,
        requestId: String = UUID.randomUUID().toString()
    ): Result<Repayment>

    /** Other members of the household; the signed-in user is never included. */
    // Default body keeps existing test fakes for other stories unchanged.
    suspend fun getRepaymentRecipients(householdId: String): Result<List<HouseholdMember>> =
        Result.failure(RepaymentError.Unknown)

    suspend fun submitRepayment(
        householdId: String,
        toUserId: String,
        amount: Double,
        title: String,
        requestId: String
    ): Result<Repayment>

    suspend fun markPaid(
        householdId: String,
        repaymentId: String,
        requestId: String = UUID.randomUUID().toString()
    ): Result<Unit>

    suspend fun remind(householdId: String, repaymentId: String): Result<Unit>
    suspend fun approvePayment(repaymentId: String): Result<Unit>
    suspend fun declinePayment(repaymentId: String): Result<Unit>

    // Default body keeps existing test fakes for other stories unchanged.
    suspend fun rejectRepayment(repaymentId: String, reason: String): Result<Unit> =
        Result.failure(RepaymentError.Unknown)
    suspend fun getNotifications(): Result<List<AppNotification>>
    suspend fun markNotificationsRead(): Result<Unit>
}