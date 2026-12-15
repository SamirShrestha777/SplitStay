package com.softwarica.splitstay.viewmodel.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.ExpenseHistoryItem
import com.softwarica.splitstay.repository.ExpenseRepository
import com.softwarica.splitstay.repository.ExpenseRepositoryImpl
import com.softwarica.splitstay.repository.HouseholdDetailsRepository
import com.softwarica.splitstay.repository.RepaymentRepository
import com.softwarica.splitstay.repository.RepaymentRepositoryImpl
import com.softwarica.splitstay.view.household.HouseholdOverviewUiState
import com.softwarica.splitstay.view.household.RecentExpenseItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class HouseholdOverviewViewModel(
    private val requestedHouseholdId: String?,
    private val expenseRepository: ExpenseRepository,
    private val repaymentRepository: RepaymentRepository,
    private val householdRepository: HouseholdDetailsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HouseholdOverviewUiState(isLoading = true))
    val uiState: StateFlow<HouseholdOverviewUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        loadJob = viewModelScope.launch {
            try {
                _uiState.value = fetch()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Couldn't load your household.")
                }
            }
        }
    }

    private suspend fun fetch(): HouseholdOverviewUiState {
        val userName = repaymentRepository.getCurrentUserName().getOrThrow()
        val me = repaymentRepository.currentUserId ?: error("Not signed in")

        val householdId = requestedHouseholdId
            ?: householdRepository.getMostRecentHouseholdId(me).getOrThrow()
            ?: return HouseholdOverviewUiState(userName = userName)

        val householdName = repaymentRepository.getHouseholdName(householdId).getOrThrow()
        val pending = repaymentRepository.getPendingRepayments(householdId).getOrThrow()
        val expenses = expensesSince(householdId, startOfMonthUtc())

        val recent = expenses.latest.map { expense ->
            val open = pending.filter { it.expenseId == expense.id }
            RecentExpenseItem(
                id = expense.id,
                title = expense.title,
                payerName = expense.payerName,
                paidByMe = expense.paidBy == me,
                createdAt = expense.createdAt,
                amount = expense.amount,
                youOwe = open.filter { it.fromUserId == me }.sumOf { it.amount },
                owedToYou = open.filter { it.toUserId == me }.sumOf { it.amount }
            )
        }

        // The red dot is optional, so a failure here doesn't block the screen
        val notifications = repaymentRepository.getNotifications().getOrDefault(emptyList())

        return HouseholdOverviewUiState(
            householdId = householdId,
            householdName = householdName,
            userName = userName,
            totalYouOwe = pending.filter { it.fromUserId == me }.sumOf { it.amount },
            totalOwedToYou = pending.filter { it.toUserId == me }.sumOf { it.amount },
            spentThisMonth = expenses.monthTotal,
            recentExpenses = recent,
            hasUnreadNotifications = notifications.any { !it.isRead }
        )
    }

    private data class MonthExpenses(
        val latest: List<ExpenseHistoryItem>,
        val monthTotal: Double
    )

    /** Pages through history (newest first) until it reaches an expense from before this month. */
    private suspend fun expensesSince(householdId: String, monthStart: String): MonthExpenses {
        var offset = 0
        var total = 0.0
        var latest = emptyList<ExpenseHistoryItem>()

        while (true) {
            val page = expenseRepository
                .getExpenseHistoryPage(householdId, offset, PAGE_SIZE)
                .getOrThrow()
            if (offset == 0) latest = page.items.take(RECENT_COUNT)

            // Supabase returns UTC timestamps, so the first 19 characters compare correctly
            val thisMonth = page.items.takeWhile { it.createdAt.take(19) >= monthStart }
            total += thisMonth.sumOf { it.amount }

            if (!page.hasMore || thisMonth.size < page.items.size) break
            offset = page.nextOffset
        }
        return MonthExpenses(latest, total)
    }

    /** Local midnight on the 1st of this month, written in UTC. */
    private fun startOfMonthUtc(): String {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(start)
    }

    class Factory(
        private val householdId: String? = null,
        private val expenseRepository: ExpenseRepository = ExpenseRepositoryImpl(),
        private val repaymentRepository: RepaymentRepository = RepaymentRepositoryImpl(),
        private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HouseholdOverviewViewModel(
                householdId, expenseRepository, repaymentRepository, householdRepository
            ) as T
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val RECENT_COUNT = 3
    }
}
