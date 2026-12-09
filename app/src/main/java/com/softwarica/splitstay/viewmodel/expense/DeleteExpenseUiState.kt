package com.softwarica.splitstay.viewmodel.expense

data class DeleteExpenseUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val title: String = "",
    val formattedAmount: String = "",
    val payerName: String = "",
    val participantCount: Int = 0,
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
    val isDeleted: Boolean = false
)