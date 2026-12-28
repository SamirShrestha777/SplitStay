package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmRepaymentCoordinatorTest {

    private val item = RepaymentItem("r1", "Ram", "R", "Says they paid", 100.0, awaitingApproval = true)

    @Test
    fun onlyIncomingAwaitingRequest_canBeConfirmed() {
        val coordinator = ConfirmRepaymentCoordinator(FakeConfirmRepository())

        assertTrue(coordinator.canConfirm(item, RepaymentUiState(youAreOwed = listOf(item))))
        assertFalse(coordinator.canConfirm(item, RepaymentUiState(youOwe = listOf(item))))
        assertFalse(
            coordinator.canConfirm(
                item,
                RepaymentUiState(youAreOwed = listOf(item.copy(awaitingApproval = false)))
            )
        )
    }

    @Test
    fun secondTap_isBlockedWhileBusy() {
        val coordinator = ConfirmRepaymentCoordinator(FakeConfirmRepository())
        val busy = RepaymentUiState(youAreOwed = listOf(item), busyItemId = item.id)

        assertFalse(coordinator.canConfirm(item, busy))
    }

    @Test
    fun successAndAlreadyProcessed_areReported() = runBlocking {
        val repo = FakeConfirmRepository()
        val coordinator = ConfirmRepaymentCoordinator(repo)

        assertEquals(ConfirmOutcome.Success, coordinator.submit(item))

        repo.result = Result.failure(RepaymentError.AlreadyProcessed)
        assertEquals(
            ConfirmOutcome.Failure("This repayment has already been processed."),
            coordinator.submit(item)
        )
    }
}

private class FakeConfirmRepository : RepaymentRepository {
    override val currentUserId: String? = "recipient"
    var result: Result<Unit> = Result.success(Unit)

    override suspend fun approvePayment(repaymentId: String): Result<Unit> = result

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
    override suspend fun declinePayment(repaymentId: String): Result<Unit> = unused()
    override suspend fun getNotifications(): Result<List<AppNotification>> = unused()
    override suspend fun markNotificationsRead(): Result<Unit> = unused()
}
