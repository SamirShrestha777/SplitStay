package com.softwarica.splitstay.viewmodel.budget

import com.softwarica.splitstay.model.BudgetSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.YearMonth

class BudgetHelpersTest {

    @Test
    fun underBudget_computesRemainingProgressAndNotOverBudget() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 12),
            amountLimit = 40_000.0,
            spent = 24_000.0
        )

        assertTrue(summary.hasBudget)
        assertEquals(16_000.0, summary.remaining, 0.001)
        assertEquals(0.6f, summary.progress, 0.0001f)
        assertFalse(summary.isOverBudget)
        assertEquals(0.0, summary.overAmount, 0.001)
    }

    @Test
    fun exactLimit_hasZeroRemainingFullProgressAndNotOverBudget() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 12),
            amountLimit = 20_000.0,
            spent = 20_000.0
        )

        assertTrue(summary.hasBudget)
        assertEquals(0.0, summary.remaining, 0.001)
        assertEquals(1.0f, summary.progress, 0.0001f)
        assertFalse(summary.isOverBudget)
        assertEquals(0.0, summary.overAmount, 0.001)
    }

    @Test
    fun overBudget_clampsProgressToOneAndReportsOverAmount() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 12),
            amountLimit = 20_000.0,
            spent = 25_500.0
        )

        assertTrue(summary.hasBudget)
        assertEquals(-5_500.0, summary.remaining, 0.001)
        assertEquals(1.0f, summary.progress, 0.0001f)
        assertTrue(summary.isOverBudget)
        assertEquals(5_500.0, summary.overAmount, 0.001)
    }

    @Test
    fun negativeSpent_clampsProgressToZero() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 12),
            amountLimit = 10_000.0,
            spent = -500.0
        )

        assertEquals(0.0f, summary.progress, 0.0001f)
        assertFalse(summary.isOverBudget)
        assertEquals(0.0, summary.overAmount, 0.001)
    }

    @Test
    fun noBudget_reportsFalseZeroProgressAndZeroOverAmount() {
        val summary = BudgetSummary(
            month = YearMonth.of(2026, 12),
            amountLimit = null,
            spent = 12_500.0
        )

        assertFalse(summary.hasBudget)
        assertEquals(0.0, summary.remaining, 0.001)
        assertEquals(0.0f, summary.progress, 0.0001f)
        assertFalse(summary.isOverBudget)
        assertEquals(0.0, summary.overAmount, 0.001)
    }

    @Test
    fun monthNavigation_handlesYearBoundaries() {
        val jan2026 = YearMonth.of(2026, 1)
        val dec2026 = YearMonth.of(2026, 12)

        assertEquals(YearMonth.of(2025, 12), previousBudgetMonth(jan2026))
        assertEquals(YearMonth.of(2027, 1), nextBudgetMonth(dec2026))
        assertEquals("December 2026", formatBudgetMonthLabel(dec2026))
    }

    @Test
    fun currentBudgetMonth_usesAsiaKathmanduTimezone() {
        // 2026-12-31T19:00:00Z is 2027-01-01 00:45 in Asia/Kathmandu (+05:45)
        val instant = Instant.parse("2026-12-31T19:00:00Z")
        val kathmanduClock = Clock.fixed(instant, KATHMANDU_ZONE_ID)

        assertEquals(YearMonth.of(2027, 1), currentBudgetMonth(kathmanduClock))
    }

    @Test
    fun formatBudgetNpr_matchesOverviewFormatting() {
        assertEquals("NPR 0", formatBudgetNpr(0.0))
        assertEquals("NPR 40,000", formatBudgetNpr(40_000.0))
        assertEquals("NPR 24,920.50", formatBudgetNpr(24_920.5))
    }
}
