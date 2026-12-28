package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.AppNotification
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

class EditRepaymentCoordinatorTest {

    private class FakeEditRepaymentRepository(
        override val currentUserId: String = "sender-1"
    ) : RepaymentRepository {

        val repayments = linkedMapOf<String, Repayment>()
        val editRequestIds = mutableListOf<String>()
        var nextEditError: Throwable? = null

        override suspend fun getCurrentUserName(): Result<String> = Result.success("Samir")
        override suspend fun getHouseholdName(householdId: String): Result<String> =
            Result.success("Test Hostel")

        override suspend fun getPendingRepayments(householdId: String): Result<List<Repayment>> =
            Result.success(repayments.values.filter { it.status != RepaymentStatus.PAID })

        override suspend fun getRepaymentForEdit(
            householdId: String,
            repaymentId: String
        ): Result<Repayment> {
            val row = repayments[repaymentId] ?: return Result.failure(RepaymentError.NotFound)
            if (row.fromUserId != currentUserId) return Result.failure(RepaymentError.NotSender)
            if (row.status != RepaymentStatus.PENDING) {
                return Result.failure(RepaymentError.AlreadyProcessed)
            }
            return Result.success(row)
        }

        override suspend fun editPendingRepayment(
            householdId: String,
            repaymentId: String,
            title: String,
            amount: Double,
            expectedVersion: Int,
            requestId: String
        ): Result<Repayment> {
            editRequestIds.add(requestId)
            nextEditError?.let { err ->
                nextEditError = null
                return Result.failure(err)
            }

            val existing = repayments[repaymentId] ?: return Result.failure(RepaymentError.NotFound)
            if (existing.fromUserId != currentUserId) return Result.failure(RepaymentError.NotSender)
            if (existing.status != RepaymentStatus.PENDING) {
                return Result.failure(RepaymentError.AlreadyProcessed)
            }
            if (existing.version != expectedVersion) {
                return Result.failure(RepaymentError.StaleEdit)
            }

            val updated = existing.copy(
                title = title,
                amount = amount,
                version = existing.version + 1
            )
            repayments[repaymentId] = updated
            return Result.success(updated)
        }

        override suspend fun submitRepayment(
            householdId: String,
            toUserId: String,
            amount: Double,
            title: String,
            requestId: String
        ): Result<Repayment> = Result.failure(RepaymentError.Unknown)

        override suspend fun markPaid(
            householdId: String,
            repaymentId: String,
            requestId: String
        ): Result<Unit> = Result.success(Unit)

        override suspend fun remind(householdId: String, repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun approvePayment(repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun declinePayment(repaymentId: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun getNotifications(): Result<List<AppNotification>> =
            Result.success(emptyList())

        override suspend fun markNotificationsRead(): Result<Unit> = Result.success(Unit)
    }

    private fun samplePending(
        id: String = "rep-1",
        fromUserId: String = "sender-1",
        status: RepaymentStatus = RepaymentStatus.PENDING,
        version: Int = 1
    ) = Repayment(
        id = id,
        householdId = "hh-1",
        title = "Water Bill",
        fromUserId = fromUserId,
        fromName = "Samir",
        toUserId = "receiver-1",
        toName = "Nosin",
        amount = 250.0,
        status = status,
        version = version
    )

    @Test
    fun senderSuccessfullyEditsOwnPendingRepayment_updatesCorrectRecord() = runBlocking {
        val repo = FakeEditRepaymentRepository().apply {
            repayments["rep-1"] = samplePending()
            repayments["rep-2"] = samplePending(id = "rep-2").copy(title = "Other", amount = 100.0)
        }
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo) { "req-1" }

        val loaded = coordinator.load(EditRepaymentUiState())
        assertFalse(loaded.isLoading)
        assertEquals("Water Bill", loaded.title)
        assertEquals("250", loaded.amountText)

        var latest = loaded.copy(title = "Water & Filter", amountText = "325.50")
        latest = coordinator.save(latest) { latest = it }

        assertTrue(latest.isSaved)
        assertEquals(2, latest.expectedVersion)
        assertEquals(2, repo.repayments.size)
        assertEquals("Water & Filter", repo.repayments["rep-1"]?.title)
        assertEquals(325.50, repo.repayments["rep-1"]?.amount ?: 0.0, 0.001)
        assertEquals("Other", repo.repayments["rep-2"]?.title)
    }

    @Test
    fun senderCannotEditAnotherUsersRepayment() = runBlocking {
        val repo = FakeEditRepaymentRepository(currentUserId = "sender-1").apply {
            repayments["rep-1"] = samplePending(fromUserId = "other-user")
        }
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo)

        val loaded = coordinator.load(EditRepaymentUiState())
        assertTrue(loaded.isPermanentError)
        assertNotNull(loaded.loadError)
        assertTrue(requireNotNull(loaded.loadError).contains("owe", ignoreCase = true) || loaded.loadError.contains("edit"))

        val directSave = coordinator.save(
            EditRepaymentUiState(isLoading = false, title = "Hack", amountText = "10")
        ) {}
        assertTrue(directSave.isPermanentError)
        assertFalse(directSave.isSaved)
    }

    @Test
    fun paidRepaymentCannotBeEdited() = runBlocking {
        val repo = FakeEditRepaymentRepository().apply {
            repayments["rep-1"] = samplePending(status = RepaymentStatus.PAID)
        }
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo)

        val loaded = coordinator.load(EditRepaymentUiState())
        assertTrue(loaded.isPermanentError)
        assertFalse(loaded.isSaved)

        val saveResult = coordinator.save(
            EditRepaymentUiState(isLoading = false, title = "Edited", amountText = "500")
        ) {}
        assertTrue(saveResult.isPermanentError)
        assertFalse(saveResult.isSaved)
        assertEquals(250.0, repo.repayments["rep-1"]!!.amount, 0.001)
    }

    @Test
    fun awaitingApprovalRepaymentCannotBeEdited() = runBlocking {
        val repo = FakeEditRepaymentRepository().apply {
            repayments["rep-1"] = samplePending(status = RepaymentStatus.AWAITING_APPROVAL)
        }
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo)

        val loaded = coordinator.load(EditRepaymentUiState())
        assertTrue(loaded.isPermanentError)

        val saveResult = coordinator.save(
            EditRepaymentUiState(isLoading = false, title = "Edited", amountText = "500")
        ) {}
        assertTrue(saveResult.isPermanentError)
        assertFalse(saveResult.isSaved)
    }

    @Test
    fun concurrentModification_detectedAndNewerServerDataNeverOverwritten_andReloadRestoresLatest() = runBlocking {
        val repo = FakeEditRepaymentRepository().apply {
            repayments["rep-1"] = samplePending(version = 1)
        }
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo)

        val loaded = coordinator.load(EditRepaymentUiState())
        assertEquals(1, loaded.expectedVersion)

        // Simulate another update landing on the server before user saves
        repo.repayments["rep-1"] = repo.repayments["rep-1"]!!.copy(
            title = "Newer Server Title",
            amount = 999.0,
            version = 2
        )

        var afterConflict = loaded.copy(title = "Stale Client Title", amountText = "111")
        afterConflict = coordinator.save(afterConflict) { afterConflict = it }

        assertTrue(afterConflict.isStaleConflict)
        assertFalse(afterConflict.isSaved)
        assertNotNull(afterConflict.submitError)
        // Newer server data is preserved
        assertEquals("Newer Server Title", repo.repayments["rep-1"]?.title)
        assertEquals(999.0, repo.repayments["rep-1"]?.amount ?: 0.0, 0.001)
        assertEquals(2, repo.repayments["rep-1"]?.version)

        // Reload retrieves the latest server data
        val reloaded = coordinator.load(afterConflict, isConflictReload = true)
        assertFalse(reloaded.isStaleConflict)
        assertEquals("Newer Server Title", reloaded.title)
        assertEquals("999", reloaded.amountText)
        assertEquals(2, reloaded.expectedVersion)
        assertNotNull(reloaded.reloadedMessage)
    }

    @Test
    fun editRetryAfterNetworkFailure_reusesSameRequestIdAndDoesNotCreateDuplicate() = runBlocking {
        val repo = FakeEditRepaymentRepository().apply {
            repayments["rep-1"] = samplePending(version = 1)
        }
        var seq = 0
        val coordinator = EditRepaymentCoordinator("hh-1", "rep-1", repo) { "edit-req-${++seq}" }

        val loaded = coordinator.load(EditRepaymentUiState())
        repo.nextEditError = RepaymentError.Network

        var afterFail = loaded.copy(title = "Updated Rent", amountText = "400")
        afterFail = coordinator.save(afterFail) { afterFail = it }

        assertFalse(afterFail.isSaved)
        assertEquals("edit-req-1", afterFail.pendingRequestId)

        var afterRetry = afterFail
        afterRetry = coordinator.save(afterRetry) { afterRetry = it }
        assertTrue(afterRetry.isSaved)
        assertNull(afterRetry.pendingRequestId)
        assertEquals(listOf("edit-req-1", "edit-req-1"), repo.editRequestIds)
        assertEquals(1, repo.repayments.size)
        assertEquals("Updated Rent", repo.repayments["rep-1"]?.title)
    }
}
