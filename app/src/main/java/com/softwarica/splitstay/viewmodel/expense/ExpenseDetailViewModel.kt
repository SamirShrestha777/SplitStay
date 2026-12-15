package com.softwarica.splitstay.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.ExpenseDetail
import com.softwarica.splitstay.repository.ExpenseError
import com.softwarica.splitstay.repository.ExpenseRepository
import com.softwarica.splitstay.repository.ExpenseRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale

class ExpenseDetailViewModel(
    private val householdId: String,
    private val expenseId: String,
    private val repository: ExpenseRepository = ExpenseRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseDetailUiState())
    val uiState: StateFlow<ExpenseDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadExpense(isReload = false, showUpdatedSnackbar = false)
    }

    fun retryLoad() {
        val current = _uiState.value
        if (current.isPermanentError || current.isLoading || current.isReloading) return
        loadExpense(isReload = false, showUpdatedSnackbar = false)
    }

    fun reload(showUpdatedSnackbar: Boolean = false) {
        val current = _uiState.value
        if (current.isLoading || current.isReloading || current.isPermanentError) return
        loadExpense(isReload = true, showUpdatedSnackbar = showUpdatedSnackbar)
    }

    fun onSnackbarMessageShown() {
        _uiState.update { current ->
            if (current.snackbarMessage == null) current else current.copy(snackbarMessage = null)
        }
    }

    private fun loadExpense(isReload: Boolean, showUpdatedSnackbar: Boolean) {
        _uiState.update { current ->
            if (isReload) {
                current.copy(
                    isReloading = true,
                    snackbarMessage = null
                )
            } else {
                current.copy(
                    isLoading = true,
                    isReloading = false,
                    loadError = null,
                    isPermanentError = false,
                    snackbarMessage = null
                )
            }
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            repository.getExpenseDetail(
                householdId = householdId,
                expenseId = expenseId
            ).fold(
                onSuccess = { detail ->
                    val currentUserId = repository.currentUserId()
                    val nextState = mapDetailToUiState(
                        detail = detail,
                        currentUserId = currentUserId,
                        snackbarMessage = if (showUpdatedSnackbar) "Expense updated" else null
                    )
                    _uiState.value = nextState
                },
                onFailure = { error ->
                    val isPermanent = isPermanentLoadError(error)
                    _uiState.update { current ->
                        if (!isReload || isPermanent) {
                            current.copy(
                                isLoading = false,
                                isReloading = false,
                                isPermanentError = isPermanent,
                                loadError = friendlyErrorMessage(error)
                            )
                        } else {
                            current.copy(
                                isReloading = false,
                                snackbarMessage = "Couldn't refresh expense details. Check your connection and try again."
                            )
                        }
                    }
                }
            )
        }
    }

    private fun mapDetailToUiState(
        detail: ExpenseDetail,
        currentUserId: String?,
        snackbarMessage: String?
    ): ExpenseDetailUiState {
        val memberById = detail.members.associateBy { it.userId }

        fun resolveName(userId: String): String {
            val rawName = memberById[userId]?.name ?: detail.fallbackNamesById[userId]
            return rawName?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"
        }

        val expense = detail.expense
        val payerId = expense.paidBy.trim()
        val isPayerCurrentUser = !currentUserId.isNullOrBlank() && payerId == currentUserId

        val distinctSplits = detail.splits
            .asSequence()
            .filter { it.userId.isNotBlank() }
            .distinctBy { it.userId }
            .map { split ->
                split to parseJoinedAtInstant(memberById[split.userId]?.joinedAt.orEmpty())
            }
            .sortedWith(
                compareBy(
                    { it.second == null },
                    { it.second },
                    { it.first.userId.lowercase(Locale.ROOT) }
                )
            )
            .map { it.first }
            .toList()

        val includedParticipants = distinctSplits.map { split ->
            val shareLabel = if (split.share.isFinite()) {
                formatExpenseNpr(toExpensePaisa(split.share))
            } else {
                "Invalid"
            }
            ExpenseDetailParticipantUi(
                userId = split.userId,
                displayName = resolveName(split.userId),
                isCurrentUser = !currentUserId.isNullOrBlank() && split.userId == currentUserId,
                isPayer = split.userId == payerId,
                formattedShare = shareLabel
            )
        }

        val splitUserIds = distinctSplits.map { it.userId }.toSet()
        val notInSplitMembers = detail.members
            .filter { it.userId.isNotBlank() && it.userId !in splitUserIds }
            .map { member ->
                ExpenseDetailExcludedMemberUi(
                    userId = member.userId,
                    displayName = resolveName(member.userId),
                    isCurrentUser = !currentUserId.isNullOrBlank() && member.userId == currentUserId,
                    isPayer = member.userId == payerId
                )
            }

        val totalCheck = checkExpenseSplitTotal(
            expenseAmount = expense.amount,
            splitShares = distinctSplits.map { it.share }
        )

        val formattedAmount = if (expense.amount.isFinite()) {
            formatExpenseNpr(totalCheck.totalPaisa)
        } else {
            "Invalid"
        }

        val sharesTotalSummary = if (totalCheck.isValid) {
            "Shares add up to ${formatExpenseNpr(totalCheck.totalPaisa)}"
        } else {
            null
        }

        val shareMismatchError = when {
            totalCheck.isValid -> null
            !totalCheck.hasSplits ->
                "Split breakdown is missing for this expense. Reload to check for updates."
            !expense.amount.isFinite() ->
                "Expense total is invalid. Reload to check for updates."
            distinctSplits.any { !it.share.isFinite() || it.share < 0.0 } ->
                "One or more saved shares are invalid. Reload to check for updates."
            else ->
                "Saved shares add up to ${formatExpenseNpr(totalCheck.sharesSumPaisa)}, " +
                    "which differs from the total ${formatExpenseNpr(totalCheck.totalPaisa)}. " +
                    "Reload to verify."
        }

        return ExpenseDetailUiState(
            isLoading = false,
            isReloading = false,
            loadError = null,
            isPermanentError = false,
            householdName = detail.householdName,
            title = expense.title.trim().ifEmpty { "Untitled expense" },
            formattedAmount = formattedAmount,
            formattedDateTime = formatExpenseDateTime(expense.createdAt),
            payerUserId = payerId,
            payerName = if (payerId.isEmpty()) "Unknown" else resolveName(payerId),
            isPayerCurrentUser = isPayerCurrentUser,
            isPayerInSplit = payerId in splitUserIds,
            canModify = isPayerCurrentUser,
            includedParticipants = includedParticipants,
            notInSplitMembers = notInSplitMembers,
            sharesTotalSummary = sharesTotalSummary,
            shareMismatchError = shareMismatchError,
            snackbarMessage = snackbarMessage
        )
    }

    private fun isPermanentLoadError(error: Throwable): Boolean {
        return error is ExpenseError.NotFound || error is ExpenseError.NotMember
    }

    private fun friendlyErrorMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.NotFound -> "This expense could not be found."
            is ExpenseError.NotMember -> "You are not an active member of this household."
            is ExpenseError.Network -> "Couldn't load expense. Check your connection and try again."
            else -> "Something went wrong. Try again."
        }
    }

    class Factory(
        private val householdId: String,
        private val expenseId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseDetailViewModel(
                householdId = householdId,
                expenseId = expenseId
            ) as T
        }
    }
}
