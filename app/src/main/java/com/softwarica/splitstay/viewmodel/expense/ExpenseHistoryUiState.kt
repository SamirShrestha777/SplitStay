package com.softwarica.splitstay.viewmodel.expense

/**
 * UI representation of a single row in the household expense history list.
 */
data class ExpenseHistoryRowUi(
    val id: String,
    val title: String,
    val formattedAmount: String,
    val payerName: String,
    val formattedDateTime: String,
    val canEdit: Boolean = false
)

/**
 * UI state for the Expense History screen.
 */
data class ExpenseHistoryUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val expenses: List<ExpenseHistoryRowUi> = emptyList(),
    val errorMessage: String? = null,
    val loadMoreError: String? = null,
    val snackbarMessage: String? = null
)
