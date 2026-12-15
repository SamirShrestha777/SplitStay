package com.softwarica.splitstay.viewmodel.expense

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ExpenseDetailHelpersTest {

    @Test
    fun exactEqualSplitSum_matchesTotalInPaisa() {
        val result = checkExpenseSplitTotal(
            expenseAmount = 100.00,
            splitShares = listOf(33.34, 33.33, 33.33)
        )

        assertTrue(result.hasSplits)
        assertTrue(result.isValid)
        assertEquals(10000L, result.totalPaisa)
        assertEquals(10000L, result.sharesSumPaisa)
        assertEquals("NPR 100.00", formatExpenseNpr(result.totalPaisa))
    }

    @Test
    fun offByOnePaisaShort_reportsInvalidMismatch() {
        val result = checkExpenseSplitTotal(
            expenseAmount = 100.00,
            splitShares = listOf(33.33, 33.33, 33.33)
        )

        assertTrue(result.hasSplits)
        assertFalse(result.isValid)
        assertEquals(10000L, result.totalPaisa)
        assertEquals(9999L, result.sharesSumPaisa)
    }

    @Test
    fun offByOnePaisaOver_reportsInvalidMismatch() {
        val result = checkExpenseSplitTotal(
            expenseAmount = 100.00,
            splitShares = listOf(33.35, 33.33, 33.33)
        )

        assertTrue(result.hasSplits)
        assertFalse(result.isValid)
        assertEquals(10000L, result.totalPaisa)
        assertEquals(10001L, result.sharesSumPaisa)
    }

    @Test
    fun emptySplitList_reportsNoSplitsAndInvalid() {
        val result = checkExpenseSplitTotal(
            expenseAmount = 100.00,
            splitShares = emptyList()
        )

        assertFalse(result.hasSplits)
        assertFalse(result.isValid)
        assertEquals(10000L, result.totalPaisa)
        assertEquals(0L, result.sharesSumPaisa)
    }

    @Test
    fun zeroPointZeroOneAcrossTwoMembersWithZeroShare_isValid() {
        val result = checkExpenseSplitTotal(
            expenseAmount = 0.01,
            splitShares = listOf(0.01, 0.00)
        )

        assertTrue(result.hasSplits)
        assertTrue(result.isValid)
        assertEquals(1L, result.totalPaisa)
        assertEquals(1L, result.sharesSumPaisa)
        assertEquals("NPR 0.01", formatExpenseNpr(toExpensePaisa(0.01)))
        assertEquals("NPR 0.00", formatExpenseNpr(toExpensePaisa(0.00)))
    }

    @Test
    fun doubleDriftZeroPointOnePlusZeroPointTwo_avoidsFloatingPointMismatch() {
        // In IEEE-754 Double arithmetic, 0.1 + 0.2 == 0.30000000000000004 != 0.3
        val exactTotalResult = checkExpenseSplitTotal(
            expenseAmount = 0.3,
            splitShares = listOf(0.1, 0.2)
        )
        assertTrue(exactTotalResult.isValid)
        assertEquals(30L, exactTotalResult.totalPaisa)
        assertEquals(30L, exactTotalResult.sharesSumPaisa)

        val driftedAmountResult = checkExpenseSplitTotal(
            expenseAmount = 0.1 + 0.2,
            splitShares = listOf(0.1, 0.2)
        )
        assertTrue(driftedAmountResult.isValid)
        assertEquals(30L, driftedAmountResult.totalPaisa)
        assertEquals(30L, driftedAmountResult.sharesSumPaisa)
    }

    @Test
    fun additionalClassicDoubleDriftSums_stayExactInPaisa() {
        val nineteenNinetyNine = checkExpenseSplitTotal(
            expenseAmount = 19.99,
            splitShares = listOf(6.67, 6.66, 6.66)
        )
        assertTrue(nineteenNinetyNine.isValid)
        assertEquals(1999L, nineteenNinetyNine.totalPaisa)

        val twentyNineNinetySeven = checkExpenseSplitTotal(
            expenseAmount = 29.97,
            splitShares = listOf(9.99, 9.99, 9.99)
        )
        assertTrue(twentyNineNinetySeven.isValid)
        assertEquals(2997L, twentyNineNinetySeven.totalPaisa)
    }

    @Test
    fun negativeOrNonFiniteValues_areRejectedSafely() {
        assertFalse(checkExpenseSplitTotal(0.0, listOf(0.0)).isValid)
        assertFalse(checkExpenseSplitTotal(-10.0, listOf(10.0)).isValid)
        assertFalse(checkExpenseSplitTotal(10.0, listOf(11.0, -1.0)).isValid)
        assertFalse(checkExpenseSplitTotal(Double.NaN, listOf(10.0)).isValid)
        assertFalse(checkExpenseSplitTotal(10.0, listOf(Double.POSITIVE_INFINITY)).isValid)
    }

    @Test
    fun formatExpenseDateTime_formatsDateAndLocalTime() {
        val today = LocalDate.of(2026, 12, 12)

        assertEquals(
            "Today · 2:15 PM",
            formatExpenseDateTime(
                raw = "2026-12-12T14:15:00Z",
                zoneId = ZoneOffset.UTC,
                todayProvider = { today }
            )
        )
        assertEquals(
            "Yesterday · 9:05 AM",
            formatExpenseDateTime(
                raw = "2026-12-11T09:05:00Z",
                zoneId = ZoneOffset.UTC,
                todayProvider = { today }
            )
        )
        assertEquals(
            "5 Nov · 8:30 PM",
            formatExpenseDateTime(
                raw = "2026-11-05T20:30:00Z",
                zoneId = ZoneOffset.UTC,
                todayProvider = { today }
            )
        )
        assertEquals(
            "5 Nov 2025 · 8:30 PM",
            formatExpenseDateTime(
                raw = "2025-11-05T20:30:00Z",
                zoneId = ZoneOffset.UTC,
                todayProvider = { today }
            )
        )
    }
}
