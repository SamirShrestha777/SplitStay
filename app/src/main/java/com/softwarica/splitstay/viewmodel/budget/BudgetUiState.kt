package com.softwarica.splitstay.viewmodel.budget

import com.softwarica.splitstay.model.BudgetSummary
import java.time.Clock
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val KATHMANDU_ZONE_ID: ZoneId = ZoneId.of("Asia/Kathmandu")

private val BUDGET_MONTH_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

fun currentBudgetMonth(clock: Clock = Clock.system(KATHMANDU_ZONE_ID)): YearMonth =
    YearMonth.now(clock)

fun previousBudgetMonth(month: YearMonth): YearMonth = month.minusMonths(1)

fun nextBudgetMonth(month: YearMonth): YearMonth = month.plusMonths(1)

fun formatBudgetMonthLabel(month: YearMonth): String =
    month.format(BUDGET_MONTH_FORMATTER)

fun formatBudgetNpr(value: Double): String =
    if (value % 1.0 == 0.0) "NPR %,.0f".format(Locale.US, value)
    else "NPR %,.2f".format(Locale.US, value)

sealed interface BudgetStatus {
    data object Loading : BudgetStatus
    data class Error(val message: String) : BudgetStatus
    data class Content(val summary: BudgetSummary) : BudgetStatus
    data object EmptyOwner : BudgetStatus
    data object EmptyMember : BudgetStatus
}

data class BudgetUiState(
    val selectedMonth: YearMonth = currentBudgetMonth(),
    val status: BudgetStatus = BudgetStatus.Loading,
    val isOwner: Boolean = false
)
