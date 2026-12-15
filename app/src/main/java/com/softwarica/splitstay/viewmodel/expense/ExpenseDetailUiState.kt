package com.softwarica.splitstay.viewmodel.expense

data class ExpenseDetailParticipantUi(
    val userId: String,
    val displayName: String,
    val isCurrentUser: Boolean,
    val isPayer: Boolean,
    val formattedShare: String
)

data class ExpenseDetailExcludedMemberUi(
    val userId: String,
    val displayName: String,
    val isCurrentUser: Boolean,
    val isPayer: Boolean
)

/**
 * UI state for the read-only Expense Detail screen.
 */
data class ExpenseDetailUiState(
    val isLoading: Boolean = true,
    val isReloading: Boolean = false,
    val loadError: String? = null,
    val isPermanentError: Boolean = false,
    val householdName: String = "",
    val title: String = "",
    val formattedAmount: String = "",
    val formattedDateTime: String = "",
    val payerUserId: String = "",
    val payerName: String = "",
    val isPayerCurrentUser: Boolean = false,
    val isPayerInSplit: Boolean = true,
    val canModify: Boolean = false,
    val includedParticipants: List<ExpenseDetailParticipantUi> = emptyList(),
    val notInSplitMembers: List<ExpenseDetailExcludedMemberUi> = emptyList(),
    val sharesTotalSummary: String? = null,
    val shareMismatchError: String? = null,
    val snackbarMessage: String? = null
)
