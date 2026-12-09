package com.softwarica.splitstay.viewmodel.expense

import com.softwarica.splitstay.model.HouseholdMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ExpenseShareSplitTest {

    private fun member(
        userId: String,
        joinedAt: String,
        role: String = "member",
        name: String = userId
    ) = HouseholdMember(
        householdId = "hh-1",
        userId = userId,
        role = role,
        joinedAt = joinedAt,
        name = name
    )

    private fun parseNprToPaisa(formatted: String): Long {
        require(formatted.startsWith("NPR ")) { "Expected NPR prefix, got: $formatted" }
        return BigDecimal(formatted.removePrefix("NPR ")).movePointRight(2).longValueExact()
    }

    @Test
    fun split100_00AcrossThreeMembers_gives33_34And33_33And33_33() {
        val members = listOf(
            member("u1", "2026-12-01T10:00:00Z", role = "owner"),
            member("u2", "2026-12-02T10:00:00Z"),
            member("u3", "2026-12-03T10:00:00Z")
        )

        val preview = computeExpenseSplitPreview("100.00", members, setOf("u1", "u2", "u3"))

        assertEquals("NPR 33.34", preview.sharesByUserId["u1"])
        assertEquals("NPR 33.33", preview.sharesByUserId["u2"])
        assertEquals("NPR 33.33", preview.sharesByUserId["u3"])
        assertEquals("Shares add up to NPR 100.00", preview.totalSummary)
    }

    @Test
    fun split100_01AcrossThreeMembers_distributesExtraPaisaToFirstTwo() {
        val members = listOf(
            member("u1", "2026-12-01T10:00:00Z", role = "owner"),
            member("u2", "2026-12-02T10:00:00Z"),
            member("u3", "2026-12-03T10:00:00Z")
        )

        val preview = computeExpenseSplitPreview("100.01", members, setOf("u1", "u2", "u3"))

        assertEquals("NPR 33.34", preview.sharesByUserId["u1"])
        assertEquals("NPR 33.34", preview.sharesByUserId["u2"])
        assertEquals("NPR 33.33", preview.sharesByUserId["u3"])
        assertEquals("Shares add up to NPR 100.01", preview.totalSummary)
    }

    @Test
    fun split0_01AcrossTwoMembers_givesFirst0_01AndSecond0_00() {
        val members = listOf(
            member("u1", "2026-12-01T10:00:00Z"),
            member("u2", "2026-12-02T10:00:00Z")
        )

        val preview = computeExpenseSplitPreview("0.01", members, setOf("u1", "u2"))

        assertEquals("NPR 0.01", preview.sharesByUserId["u1"])
        assertEquals("NPR 0.00", preview.sharesByUserId["u2"])
        assertEquals("Shares add up to NPR 0.01", preview.totalSummary)
    }

    @Test
    fun split0_07AcrossEightMembers_givesFirstSeven0_01AndLast0_00() {
        val members = (1..8).map { i ->
            member("u$i", "2026-12-0${i}T10:00:00Z")
        }
        val allIds = members.map { it.userId }.toSet()

        val preview = computeExpenseSplitPreview("0.07", members, allIds)

        for (i in 1..7) {
            assertEquals("NPR 0.01", preview.sharesByUserId["u$i"])
        }
        assertEquals("NPR 0.00", preview.sharesByUserId["u8"])
        assertEquals("Shares add up to NPR 0.07", preview.totalSummary)
    }

    @Test
    fun sumAlwaysEqualsTotalOverManyAmountsAndSizesOneToEight() {
        val amounts = listOf(
            "0.01", "0.02", "0.03", "0.07", "0.10",
            "1.00", "1.01", "2.99", "10.00", "33.33",
            "100.00", "100.01", "100.07", "999.99", "12345.67"
        )

        for (size in 1..8) {
            val members = (1..size).map { i ->
                member("u$i", "2026-12-0${i}T08:00:00Z")
            }
            val selectedIds = members.map { it.userId }.toSet()

            for (amountText in amounts) {
                val preview = computeExpenseSplitPreview(amountText, members, selectedIds)
                val expectedTotalPaisa = BigDecimal(amountText).movePointRight(2).longValueExact()
                val actualSharesPaisa = members.map { m ->
                    parseNprToPaisa(preview.sharesByUserId.getValue(m.userId))
                }

                assertEquals(
                    "Mismatch for amount=$amountText size=$size",
                    expectedTotalPaisa,
                    actualSharesPaisa.sum()
                )
                assertEquals(
                    "Shares add up to NPR $amountText",
                    preview.totalSummary
                )
            }
        }
    }

    @Test
    fun remainderRecipientsMatchAcrossAdminFirstVsJoinOrderAndAnyTapOrder() {
        val earliest = member("alice", "2026-12-01T08:00:00Z", role = "member")
        val second = member("bob", "2026-12-02T08:00:00Z", role = "member")
        val latestTransferredAdmin = member("carol", "2026-12-03T08:00:00Z", role = "owner")

        val joinDateOrder = listOf(earliest, second, latestTransferredAdmin)
        val adminFirstOrder = listOf(latestTransferredAdmin, earliest, second)
        val arbitraryOrder = listOf(second, latestTransferredAdmin, earliest)

        val tapOrderA = linkedSetOf("carol", "bob", "alice")
        val tapOrderB = linkedSetOf("bob", "alice", "carol")
        val tapOrderC = linkedSetOf("alice", "carol", "bob")

        val baseline = computeExpenseSplitPreview("100.00", joinDateOrder, tapOrderA)
        assertEquals("NPR 33.34", baseline.sharesByUserId["alice"])
        assertEquals("NPR 33.33", baseline.sharesByUserId["bob"])
        assertEquals("NPR 33.33", baseline.sharesByUserId["carol"])

        assertEquals(baseline, computeExpenseSplitPreview("100.00", adminFirstOrder, tapOrderA))
        assertEquals(baseline, computeExpenseSplitPreview("100.00", adminFirstOrder, tapOrderB))
        assertEquals(baseline, computeExpenseSplitPreview("100.00", arbitraryOrder, tapOrderC))

        val expectedParticipantOrder = listOf("alice", "bob", "carol")
        assertEquals(
            expectedParticipantOrder,
            sortExpenseParticipants(adminFirstOrder, tapOrderA).map { it.userId }
        )
        assertEquals(
            expectedParticipantOrder,
            sortExpenseParticipants(arbitraryOrder, tapOrderB).map { it.userId }
        )
    }

    @Test
    fun fractionalTimestampPointFiveAndPointFourNineOrderByInstantNotString() {
        val laterHalfSecond = member("later", "2026-12-03T10:15:30.5+00:00", role = "owner")
        val earlier490Ms = member("earlier", "2026-12-03T10:15:30.49+00:00", role = "member")

        val preview = computeExpenseSplitPreview(
            amountText = "0.01",
            members = listOf(laterHalfSecond, earlier490Ms),
            selectedIds = setOf("later", "earlier")
        )

        assertEquals("NPR 0.01", preview.sharesByUserId["earlier"])
        assertEquals("NPR 0.00", preview.sharesByUserId["later"])
    }

    @Test
    fun equalJoinedAtFallsBackToLowercaseUserIdAndUnparsableSortsLast() {
        val sameTime = "2026-12-03T10:00:00Z"
        val userB = member("b-user", sameTime)
        val userUpperA = member("A-user", sameTime)
        val invalidDate = member("00-invalid", "not-a-timestamp")
        val blankDate = member("00-blank", "")

        val sorted = sortExpenseParticipants(
            members = listOf(blankDate, userB, invalidDate, userUpperA),
            selectedIds = setOf("b-user", "A-user", "00-invalid", "00-blank")
        )

        assertEquals(
            listOf("A-user", "b-user", "00-blank", "00-invalid"),
            sorted.map { it.userId }
        )

        val preview = computeExpenseSplitPreview(
            amountText = "0.01",
            members = listOf(userB, userUpperA),
            selectedIds = setOf("b-user", "A-user")
        )
        assertEquals("NPR 0.01", preview.sharesByUserId["A-user"])
        assertEquals("NPR 0.00", preview.sharesByUserId["b-user"])
    }

    @Test
    fun invalidAndEmptyAmountsKeepNprZeroForSelectedAndNotIncludedForUnselected() {
        val members = listOf(
            member("u1", "2026-12-01T10:00:00Z"),
            member("u2", "2026-12-02T10:00:00Z")
        )
        val selected = setOf("u1")
        val invalidInputs = listOf("", "   ", "abc", "0", "-5", "1.234", "99999999999.00")

        for (input in invalidInputs) {
            val preview = computeExpenseSplitPreview(input, members, selected)
            assertEquals("Selected failed on '$input'", "NPR 0.00", preview.sharesByUserId["u1"])
            assertEquals("Unselected failed on '$input'", "Not included", preview.sharesByUserId["u2"])
            assertNull("Total summary should be null for '$input'", preview.totalSummary)
        }
    }

    @Test
    fun emptyParticipantSelection_marksAllNotIncludedAndHidesTotalSummary() {
        val members = listOf(
            member("u1", "2026-12-01T10:00:00Z"),
            member("u2", "2026-12-02T10:00:00Z")
        )

        val preview = computeExpenseSplitPreview("100.00", members, emptySet())

        assertEquals("Not included", preview.sharesByUserId["u1"])
        assertEquals("Not included", preview.sharesByUserId["u2"])
        assertNull(preview.totalSummary)
    }
}
