package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import java.util.UUID

/**
 * Coordinates idempotent repayment submissions and safe retries using a stable
 * client-generated request ID per submission attempt.
 */
class RepaymentSubmissionCoordinator(
    private val householdId: String,
    private val repository: RepaymentRepository,
    private val requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    var isInFlight: Boolean = false
        private set

    var pendingCreate: PendingCreateRepayment? = null
        private set

    var pendingMarkPaid: PendingRepaymentRetry? = null
        private set

    suspend fun submitNewRepayment(
        toUserId: String,
        amount: Double,
        title: String
    ): Result<Repayment>? {
        if (isInFlight) return null

        val existing = pendingCreate
        val requestId = if (
            existing != null &&
            existing.toUserId == toUserId &&
            existing.amount == amount &&
            existing.title == title
        ) {
            existing.requestId
        } else {
            requestIdGenerator()
        }

        return executeCreate(toUserId, amount, title, requestId)
    }

    suspend fun retryNewRepayment(): Result<Repayment>? {
        val pending = pendingCreate ?: return null
        if (isInFlight) return null
        return executeCreate(pending.toUserId, pending.amount, pending.title, pending.requestId)
    }

    suspend fun markPaid(item: RepaymentItem): Result<Unit>? {
        if (isInFlight || item.awaitingApproval) return null

        val existing = pendingMarkPaid
        val requestId = if (existing != null && existing.item.id == item.id) {
            existing.requestId
        } else {
            requestIdGenerator()
        }

        return executeMarkPaid(item, requestId)
    }

    suspend fun retryMarkPaid(): Result<Unit>? {
        val pending = pendingMarkPaid ?: return null
        if (isInFlight) return null
        return executeMarkPaid(pending.item, pending.requestId)
    }

    fun dismissPendingMarkPaid() {
        pendingMarkPaid = null
    }

    private suspend fun executeCreate(
        toUserId: String,
        amount: Double,
        title: String,
        requestId: String
    ): Result<Repayment> {
        isInFlight = true
        pendingCreate = PendingCreateRepayment(
            toUserId = toUserId,
            amount = amount,
            title = title,
            requestId = requestId,
            errorMessage = null
        )

        return try {
            val result = repository.submitRepayment(
                householdId = householdId,
                toUserId = toUserId,
                amount = amount,
                title = title,
                requestId = requestId
            )
            result.onSuccess {
                pendingCreate = null
            }.onFailure { error ->
                pendingCreate = if (error is RepaymentError.Network) {
                    PendingCreateRepayment(
                        toUserId = toUserId,
                        amount = amount,
                        title = title,
                        requestId = requestId,
                        errorMessage = friendlyRepaymentError(error)
                    )
                } else {
                    null
                }
            }
            result
        } finally {
            isInFlight = false
        }
    }

    private suspend fun executeMarkPaid(
        item: RepaymentItem,
        requestId: String
    ): Result<Unit> {
        isInFlight = true
        return try {
            val result = repository.markPaid(householdId, item.id, requestId)
            result.onSuccess {
                pendingMarkPaid = null
            }.onFailure { error ->
                pendingMarkPaid = if (error is RepaymentError.Network) {
                    PendingRepaymentRetry(
                        item = item,
                        requestId = requestId,
                        message = friendlyRepaymentError(error)
                    )
                } else {
                    null
                }
            }
            result
        } finally {
            isInFlight = false
        }
    }
}
