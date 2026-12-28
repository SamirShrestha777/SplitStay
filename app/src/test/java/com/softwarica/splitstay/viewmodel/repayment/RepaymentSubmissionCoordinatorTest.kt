package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepaymentSubmissionCoordinatorTest {

    private class FakeRepaymentRepository : RepaymentRepository {
        override val currentUserId: String = "user-1"

        val storedByRequestId = linkedMapOf<String, Repayment>()
        val submittedRequestIds = mutableListOf<String>()
        val markPaidRequestIds = mutableListOf<String>()

        var nextCreateError: Throwable? = null
        var nextMarkPaidError: Throwable? = null
        var simulateDelayMs: Long = 0L

        override suspend fun getCurrentUserName(): Result<String> = Result.success("Samir")
        override suspend fun getHouseholdName(householdId: String): Result<String> =
            Result.success("Test Hostel")

        override suspend fun getPendingRepayments(householdId: String): Result<List<Repayment>> =
            Result.success(storedByRequestId.values.toList())

        override suspend fun submitRepayment(
            householdId: String,
            toUserId: String,
            amount: Double,
            title: String,
            requestId: String
        ): Result<Repayment> {
            if (simulateDelayMs > 0) delay(simulateDelayMs)
            submittedRequestIds.add(requestId)

            nextCreateError?.let { err ->
                nextCreateError = null
                return Result.failure(err)
            }

            // Simulate server-side idempotency: return existing record if requestId already seen.
            storedByRequestId[requestId]?.let { existing ->
                return Result.success(existing)
            }

            val created = Repayment(
                id = "rep-${storedByRequestId.size + 1}",
                householdId = householdId,
                title = title,
                fromUserId = currentUserId,
                fromName = "Samir",
                toUserId = toUserId,
                toName = "Nosin",
                amount = amount,
                status = RepaymentStatus.PENDING,
                requestId = requestId
            )
            storedByRequestId[requestId] = created
            return Result.success(created)
        }

        override suspend fun getRepaymentForEdit(
            householdId: String,
            repaymentId: String
        ): Result<Repayment> = Result.failure(RepaymentError.Unknown)

        override suspend fun editPendingRepayment(
            householdId: String,
            repaymentId: String,
            title: String,
            amount: Double,
            expectedVersion: Int,
            requestId: String
        ): Result<Repayment> = Result.failure(RepaymentError.Unknown)

        override suspend fun markPaid(
            householdId: String,
            repaymentId: String,
            requestId: String
        ): Result<Unit> {
            if (simulateDelayMs > 0) delay(simulateDelayMs)
            markPaidRequestIds.add(requestId)

            nextMarkPaidError?.let { err ->
                nextMarkPaidError = null
                return Result.failure(err)
            }
            return Result.success(Unit)
        }

        override suspend fun remind(householdId: String, repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun approvePayment(repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun declinePayment(repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun getNotifications(): Result<List<AppNotification>> =
            Result.success(emptyList())

        override suspend fun markNotificationsRead(): Result<Unit> =
            Result.success(Unit)
    }

    @Test
    fun firstSubmission_createsSingleRepaymentWithUniqueRequestId() = runBlocking {
        val repo = FakeRepaymentRepository()
        var seq = 0
        val coordinator = RepaymentSubmissionCoordinator("hh-1", repo) { "req-${++seq}" }

        val result = coordinator.submitNewRepayment("user-2", 500.0, "Electricity")

        assertNotNull(result)
        assertTrue(result!!.isSuccess)
        assertEquals(1, repo.storedByRequestId.size)
        assertEquals("req-1", result.getOrThrow().requestId)
        assertNull(coordinator.pendingCreate)
    }

    @Test
    fun repeatingSameRequestId_doesNotCreateDuplicateRepayment() = runBlocking {
        val repo = FakeRepaymentRepository()

        val first = repo.submitRepayment("hh-1", "user-2", 500.0, "Electricity", "req-same")
        val second = repo.submitRepayment("hh-1", "user-2", 500.0, "Electricity", "req-same")

        assertTrue(first.isSuccess)
        assertTrue(second.isSuccess)
        assertEquals(1, repo.storedByRequestId.size)
        assertEquals(first.getOrThrow().id, second.getOrThrow().id)
    }

    @Test
    fun retryingAfterNetworkFailure_reusesSameRequestIdAndCreatesOnlyOneRecord() = runBlocking {
        val repo = FakeRepaymentRepository()
        var seq = 0
        val coordinator = RepaymentSubmissionCoordinator("hh-1", repo) { "req-${++seq}" }

        repo.nextCreateError = RepaymentError.Network
        val failed = coordinator.submitNewRepayment("user-2", 250.0, "Water Bill")

        assertNotNull(failed)
        assertTrue(failed!!.isFailure)
        assertEquals(0, repo.storedByRequestId.size)
        assertNotNull(coordinator.pendingCreate)
        assertEquals("req-1", coordinator.pendingCreate!!.requestId)

        val retried = coordinator.retryNewRepayment()

        assertNotNull(retried)
        assertTrue(retried!!.isSuccess)
        assertEquals(1, repo.storedByRequestId.size)
        assertEquals(listOf("req-1", "req-1"), repo.submittedRequestIds)
        assertNull(coordinator.pendingCreate)
    }

    @Test
    fun twoDifferentSubmissions_receiveDifferentRequestIdsAndCreateTwoRecords() = runBlocking {
        val repo = FakeRepaymentRepository()
        var seq = 0
        val coordinator = RepaymentSubmissionCoordinator("hh-1", repo) { "req-${++seq}" }

        val first = coordinator.submitNewRepayment("user-2", 200.0, "Lunch")
        val second = coordinator.submitNewRepayment("user-2", 300.0, "Dinner")

        assertTrue(first!!.isSuccess)
        assertTrue(second!!.isSuccess)
        assertEquals(2, repo.storedByRequestId.size)
        assertNotEquals(first.getOrThrow().requestId, second.getOrThrow().requestId)
        assertEquals(listOf("req-1", "req-2"), repo.submittedRequestIds)
    }

    @Test
    fun rapidRepeatedSubmissionAttempts_areBlockedWhileInFlight() = runBlocking {
        val repo = FakeRepaymentRepository().apply { simulateDelayMs = 80L }
        var seq = 0
        val coordinator = RepaymentSubmissionCoordinator("hh-1", repo) { "req-${++seq}" }

        val firstCall = async { coordinator.submitNewRepayment("user-2", 150.0, "Milk") }
        delay(10L)
        val secondCall = coordinator.submitNewRepayment("user-2", 150.0, "Milk")

        assertNull(secondCall)
        assertTrue(firstCall.await()!!.isSuccess)
        assertEquals(1, repo.submittedRequestIds.size)
        assertEquals(1, repo.storedByRequestId.size)
    }

    @Test
    fun markPaidRetryAfterNetworkFailure_reusesSameRequestId() = runBlocking {
        val repo = FakeRepaymentRepository()
        var seq = 0
        val coordinator = RepaymentSubmissionCoordinator("hh-1", repo) { "req-${++seq}" }
        val item = RepaymentItem(
            id = "rep-10",
            name = "Nosin",
            initials = "NS",
            description = "Your share of Rent",
            amount = 1000.0
        )

        repo.nextMarkPaidError = RepaymentError.Network
        val failed = coordinator.markPaid(item)
        assertTrue(failed!!.isFailure)
        assertEquals("req-1", coordinator.pendingMarkPaid?.requestId)

        val retried = coordinator.retryMarkPaid()
        assertTrue(retried!!.isSuccess)
        assertEquals(listOf("req-1", "req-1"), repo.markPaidRequestIds)
        assertNull(coordinator.pendingMarkPaid)
    }

    @Test
    fun repaymentErrorMapping_returnsUserFriendlyMessagesWithoutRawExceptions() {
        assertTrue(friendlyRepaymentError(RepaymentError.Network).contains("Retry"))
        assertTrue(friendlyRepaymentError(RepaymentError.NotMember).contains("permission"))
        assertTrue(friendlyRepaymentError(RepaymentError.NotFound).contains("could not be found"))
        assertTrue(friendlyRepaymentError(RepaymentError.InvalidAmount).contains("greater than zero"))
        assertTrue(friendlyRepaymentError(RepaymentError.InvalidRecipient).contains("valid household member"))
        assertTrue(friendlyRepaymentError(RepaymentError.AlreadyProcessed).contains("already been updated"))
        assertTrue(friendlyRepaymentError(RepaymentError.DuplicateRequest).contains("already processed"))
        assertEquals(
            "Something went wrong. Please try again.",
            friendlyRepaymentError(RuntimeException("raw internal stack trace"))
        )
    }
}
