package com.softwarica.splitstay.viewmodel.expense

import com.softwarica.splitstay.model.HouseholdMember

/**
 * UI state for the Edit Expense screen.
 */
data class EditExpenseUiState(
    val isLoading: Boolean = true,
    val isReloading: Boolean = false,
    val loadError: String? = null,
    val householdName: String = "",
    val currentUserId: String? = null,
    val payerName: String = "You",
    val expectedVersion: Int = 1,
    val title: String = "",
    val amountText: String = "",
    val members: List<HouseholdMember> = emptyList(),
    val selectedParticipantIds: Set<String> = emptySet(),
    val participantShares: Map<String, String> = emptyMap(),
    val sharesTotalSummary: String? = null,
    val titleError: String? = null,
    val amountError: String? = null,
    val participantsError: String? = null,
    val firstInvalidField: ExpenseFormField? = null,
    val submitError: String? = null,
    val isStaleConflict: Boolean = false,
    val isPermanentError: Boolean = false,
    val reloadedMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)
