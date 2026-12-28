package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class RepaymentHistoryHelpersTest {

    private fun repayment(id: String, from: String, to: String, household: String = "h1") =
        Repayment(id = id, householdId = household, fromUserId = from, toUserId = to)

    @Test
    fun keepsOnlyMySentAndReceivedInThisHousehold() {
        val items = toHistoryItems(
            listOf(
                repayment("sent", "me", "a"),
                repayment("received", "a", "me"),
                repayment("others", "a", "b"),
                repayment("elsewhere", "me", "a", household = "h2")
            ),
            householdId = "h1",
            userId = "me"
        )

        assertEquals(listOf("sent", "received"), items.map { it.id })
        assertEquals(listOf(true, false), items.map { it.sentByMe })
    }

    @Test
    fun signedOutUserSeesNothing() {
        assertEquals(emptyList<RepaymentHistoryItem>(), toHistoryItems(listOf(repayment("1", "a", "b")), "h1", null))
    }

    @Test
    fun paidDateAcceptsSecondsAndMilliseconds() {
        val paid = Repayment(status = RepaymentStatus.PAID, paidAt = 1_798_416_000L)

        assertEquals("Paid 28 Dec 2026", historyDateLabel(paid))
        assertEquals("Paid 28 Dec 2026", historyDateLabel(paid.copy(paidAt = 1_798_416_000_000L)))
    }

    @Test
    fun unpaidRecordUsesCreatedDateInNepalTime() {
        val pending = Repayment(createdAt = "2026-12-27T20:00:00+00:00")

        assertEquals("Recorded 28 Dec 2026", historyDateLabel(pending))
        assertEquals("Date unavailable", historyDateLabel(Repayment()))
    }
}
