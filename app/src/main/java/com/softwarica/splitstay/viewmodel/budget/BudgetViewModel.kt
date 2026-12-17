package com.softwarica.splitstay.viewmodel.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.BudgetError
import com.softwarica.splitstay.repository.BudgetRepository
import com.softwarica.splitstay.repository.BudgetRepositoryImpl
import com.softwarica.splitstay.repository.HouseholdDetailsError
import com.softwarica.splitstay.repository.HouseholdDetailsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

class BudgetViewModel(
    private val householdId: String,
    private val budgetRepository: BudgetRepository = BudgetRepositoryImpl(),
    private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var activeLoadingMonth: YearMonth? = null
    private var generation: Long = 0L
    private var cachedIsOwner: Boolean? = null

    init {
        loadMonth(_uiState.value.selectedMonth, showLoading = true)
    }

    fun previousMonth() {
        val target = previousBudgetMonth(_uiState.value.selectedMonth)
        _uiState.update { it.copy(selectedMonth = target, status = BudgetStatus.Loading) }
        loadMonth(target, showLoading = true)
    }

    fun nextMonth() {
        val target = nextBudgetMonth(_uiState.value.selectedMonth)
        _uiState.update { it.copy(selectedMonth = target, status = BudgetStatus.Loading) }
        loadMonth(target, showLoading = true)
    }

    fun retry() {
        val currentMonth = _uiState.value.selectedMonth
        if (loadJob?.isActive == true && activeLoadingMonth == currentMonth) return
        cachedIsOwner = null
        loadMonth(currentMonth, showLoading = true, force = true)
    }

    fun refresh() {
        val state = _uiState.value
        val showLoading = state.status is BudgetStatus.Error || state.status is BudgetStatus.Loading
        loadMonth(state.selectedMonth, showLoading = showLoading)
    }

    private fun loadMonth(
        month: YearMonth,
        showLoading: Boolean,
        force: Boolean = false
    ) {
        if (!force && loadJob?.isActive == true && activeLoadingMonth == month) {
            return
        }

        loadJob?.cancel()
        activeLoadingMonth = month
        val requestGen = ++generation

        if (showLoading) {
            _uiState.update { it.copy(selectedMonth = month, status = BudgetStatus.Loading) }
        }

        loadJob = viewModelScope.launch {
            val isOwner = resolveOwnerRole(requestGen) ?: return@launch
            if (requestGen != generation) return@launch

            budgetRepository.getMonthSummary(householdId, month).fold(
                onSuccess = { summary ->
                    if (requestGen != generation) return@fold
                    activeLoadingMonth = null
                    val nextStatus = when {
                        summary.hasBudget -> BudgetStatus.Content(summary)
                        isOwner -> BudgetStatus.EmptyOwner
                        else -> BudgetStatus.EmptyMember
                    }
                    _uiState.update {
                        it.copy(
                            selectedMonth = month,
                            status = nextStatus,
                            isOwner = isOwner
                        )
                    }
                },
                onFailure = { error ->
                    if (requestGen != generation) return@fold
                    activeLoadingMonth = null
                    _uiState.update {
                        it.copy(
                            selectedMonth = month,
                            status = BudgetStatus.Error(friendlyBudgetError(error)),
                            isOwner = isOwner
                        )
                    }
                }
            )
        }
    }

    private suspend fun resolveOwnerRole(requestGen: Long): Boolean? {
        cachedIsOwner?.let { return it }

        val result = householdRepository.getHouseholdDetails(householdId)
        if (requestGen != generation) return null

        return result.fold(
            onSuccess = { details ->
                val me = householdRepository.currentUserId()
                val myMember = details.members.firstOrNull { it.userId == me }
                val owner = (myMember?.role?.equals("owner", ignoreCase = true) == true) ||
                    (me != null && details.createdBy == me)
                cachedIsOwner = owner
                owner
            },
            onFailure = { error ->
                activeLoadingMonth = null
                _uiState.update {
                    it.copy(status = BudgetStatus.Error(friendlyHouseholdError(error)))
                }
                null
            }
        )
    }

    private fun friendlyBudgetError(error: Throwable): String = when (error) {
        is BudgetError.Network ->
            "Couldn't load the budget. Check your connection and try again."
        is BudgetError.NotMember ->
            "You don't have access to this household's budget."
        is BudgetError.PermissionDenied ->
            "Your session has expired or you don't have permission to view this budget."
        else ->
            "Something went wrong while loading the budget. Try again."
    }

    private fun friendlyHouseholdError(error: Throwable): String = when (error) {
        is HouseholdDetailsError.Network ->
            "Couldn't load your household. Check your connection and try again."
        is HouseholdDetailsError.NotMember,
        is HouseholdDetailsError.NotAllowed,
        is HouseholdDetailsError.SessionInvalid ->
            "You don't have access to this household's budget."
        else ->
            "Something went wrong while loading the budget. Try again."
    }

    class Factory(
        private val householdId: String,
        private val budgetRepository: BudgetRepository = BudgetRepositoryImpl(),
        private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BudgetViewModel(householdId, budgetRepository, householdRepository) as T
    }
}
