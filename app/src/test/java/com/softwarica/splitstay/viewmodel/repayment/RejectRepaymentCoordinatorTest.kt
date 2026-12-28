package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.OUTSTANDING_REPAYMENT_STATUSES
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RejectRepaymentCoordinatorTest {

    private val item = RepaymentItem("r1", "Ram", "R", "Says they paid", 100.0, awaitingApproval = true)

    private fun dialog(reason: String = "Money not received") = RejectDialogState(item, reason)

    @Test
    fun validRejection_savesTrimmedReasonAndStatus() = runBlocking {
        val repo = FakeRejectRepository()
        val coordinator = RejectRepaymentCoordinator(repo)

        val next = coordinator.prepare(dialog("  Money not received  "))!!
        assertTrue(next.isSubmitting)
        assertEquals(RejectOutcome.Success, coordinator.submit(next))
        assertEquals(RepaymentStatus.REJECTED, repo.row.status)
        assertEquals("Money not received", repo.row.rejectionReason)
    }

    @Test
    fun emptyOrTooLongReason_isNotSubmitted() {
        val repo = FakeRejectRepository()
        val coordinator = RejectRepaymentCoordinator(repo)

        listOf("", "   \n ", "a".repeat(MAX_REJECTION_REASON_LENGTH + 1)).forEach {
            val next = coordinator.prepare(dialog(it))!!
            assertNotNull(next.reasonError)
            assertFalse(next.isSubmitting)
        }
        assertEquals(0, repo.calls)
        assertNull(coordinator.prepare(dialog("a".repeat(MAX_REJECTION_REASON_LENGTH)))!!.reasonError)
    }

    @Test
    fun unauthorizedUser_cannotReject() = runBlocking {
        val repo = FakeRejectRepository(currentUserId = "sender")

        val outcome = RejectRepaymentCoordinator(repo).submit(dialog())

        assertEquals(
            RejectOutcome.Close(friendlyRepaymentError(RepaymentError.NotRecipient)),
            outcome
        )
        assertEquals(RepaymentStatus.AWAITING_APPROVAL, repo.row.status)
    }

    @Test
    fun alreadyRejectedOrConfirmed_isNotProcessedAgain() = runBlocking {
        listOf(RepaymentStatus.REJECTED, RepaymentStatus.PAID).forEach { status ->
            val repo = FakeRejectRepository()
            repo.row = repo.row.copy(status = status)
            val before = repo.row

            val outcome = RejectRepaymentCoordinator(repo).submit(dialog())

            assertEquals(RejectOutcome.Close("This repayment has already been processed."), outcome)
            assertEquals(before, repo.row)
        }
    }

    @Test
    fun duplicateTap_isBlockedWhileSubmitting() {
        val coordinator = RejectRepaymentCoordinator(FakeRejectRepository())

        val first = coordinator.prepare(dialog())!!

        assertNull(coordinator.prepare(first))
    }

    @Test
    fun rejection_doesNotChangeOutstandingBalance() = runBlocking {
        val repo = FakeRejectRepository()
        val before = repo.row
        val totalBefore = repo.outstandingTotal()

        RejectRepaymentCoordinator(repo).submit(dialog())

        assertEquals(totalBefore, repo.outstandingTotal(), 0.001)
        assertEquals(
            before,
            repo.row.copy(status = before.status, rejectionReason = before.rejectionReason)
        )
    }

    @Test
    fun networkError_allowsRetryWithSameReason() = runBlocking {
        val repo = FakeRejectRepository()
        repo.nextError = RepaymentError.Network
        val coordinator = RejectRepaymentCoordinator(repo)

        assertTrue(coordinator.submit(dialog()) is RejectOutcome.Retry)
        assertEquals(RejectOutcome.Success, coordinator.submit(dialog()))
        assertEquals("Money not received", repo.row.rejectionReason)
    }

    @Test
    fun unknownError_showsFriendlyMessage() = runBlocking {
        val repo = FakeRejectRepository()
        repo.nextError = RepaymentError.Unknown

        assertEquals(
            RejectOutcome.Retry("Something went wrong. Please try again."),
            RejectRepaymentCoordinator(repo).submit(dialog())
        )
    }
}

/** In-memory stand-in for the server rules. It does not verify the SQL itself. */
private class FakeRejectRepository(
    override val currentUserId: String? = "recipient"
) : RepaymentRepository {
    var row = Repayment(
        id = "r1",
        fromUserId = "sender",
        toUserId = "recipient",
        amount = 100.0,
        status = RepaymentStatus.AWAITING_APPROVAL
    )
    var calls = 0
    var nextError: RepaymentError? = null

    fun outstandingTotal(): Double =
        if (row.status in OUTSTANDING_REPAYMENT_STATUSES) row.amount else 0.0

    override suspend fun rejectRepayment(repaymentId: String, reason: String): Result<Unit> {
        calls++
        nextError?.let {
            nextError = null
            return Result.failure(it)
        }
        if (currentUserId != row.toUserId) return Result.failure(RepaymentError.NotRecipient)
        if (row.status != RepaymentStatus.AWAITING_APPROVAL) {
            return Result.failure(RepaymentError.AlreadyProcessed)
        }
        row = row.copy(status = RepaymentStatus.REJECTED, rejectionReason = reason)
        return Result.success(Unit)
    }

    private fun <T> unused(): Result<T> = Result.failure(RepaymentError.Unknown)

    override suspend fun getCurrentUserName(): Result<String> = unused()
    override suspend fun getHouseholdName(householdId: String): Result<String> = unused()
    override suspend fun getPendingRepayments(householdId: String): Result<List<Repayment>> = unused()
    override suspend fun getRepaymentForEdit(householdId: String, repaymentId: String): Result<Repayment> = unused()
    override suspend fun editPendingRepayment(
        householdId: String, repaymentId: String, title: String,
        amount: Double, expectedVersion: Int, requestId: String
    ): Result<Repayment> = unused()
    override suspend fun submitRepayment(
        householdId: String, toUserId: String, amount: Double, title: String, requestId: String
    ): Result<Repayment> = unused()
    override suspend fun markPaid(householdId: String, repaymentId: String, requestId: String): Result<Unit> = unused()
    override suspend fun remind(householdId: String, repaymentId: String): Result<Unit> = unused()
    override suspend fun approvePayment(repaymentId: String): Result<Unit> = unused()
    override suspend fun declinePayment(repaymentId: String): Result<Unit> = unused()
    override suspend fun getNotifications(): Result<List<AppNotification>> = unused()
    override suspend fun markNotificationsRead(): Result<Unit> = unused()
}
