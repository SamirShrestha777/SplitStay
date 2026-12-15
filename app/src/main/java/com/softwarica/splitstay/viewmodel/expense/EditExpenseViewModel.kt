package com.softwarica.splitstay.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.ExpenseError
import com.softwarica.splitstay.repository.ExpenseRepository
import com.softwarica.splitstay.repository.ExpenseRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode


class EditExpenseViewModel(
    private val householdId: String,
    private val expenseId: String,
    private val repository: ExpenseRepository = ExpenseRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditExpenseUiState())
    val uiState: StateFlow<EditExpenseUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadExpense(isConflictReload = false)
    }

    fun retryLoad() {
        if (_uiState.value.isPermanentError) return
        loadExpense(isConflictReload = false)
    }

    /**
     * Reloads the latest expense snapshot and `version` from Supabase after a stale-edit conflict.
     */
    fun reload() {
        loadExpense(isConflictReload = true)
    }

    fun onReloadedMessageShown() {
        _uiState.update { current ->
            if (current.reloadedMessage == null) current else current.copy(reloadedMessage = null)
        }
    }

    fun onInvalidFieldFocused() {
        _uiState.update { current ->
            if (current.firstInvalidField == null) current else current.copy(firstInvalidField = null)
        }
    }

    private fun loadExpense(isConflictReload: Boolean) {
        val currentState = _uiState.value
        if (currentState.isSaving || currentState.isPermanentError) return
        if (isConflictReload && currentState.isReloading) return

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { state ->
                if (isConflictReload) {
                    state.copy(
                        isReloading = true,
                        firstInvalidField = null,
                        submitError = null,
                        reloadedMessage = null
                    )
                } else {
                    state.copy(
                        isLoading = true,
                        isReloading = false,
                        loadError = null,
                        firstInvalidField = null,
                        submitError = null,
                        isStaleConflict = false,
                        isPermanentError = false,
                        reloadedMessage = null
                    )
                }
            }

            repository.getExpenseForEdit(
                householdId = householdId,
                expenseId = expenseId
            ).fold(
                onSuccess = { data ->
                    val currentUserId = repository.currentUserId()
                    val payerMember = data.members.firstOrNull { it.userId == data.expense.paidBy }
                    val payerBaseName = payerMember?.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"
                    val payerName = if (currentUserId != null && data.expense.paidBy == currentUserId) {
                        "$payerBaseName (You)"
                    } else {
                        payerBaseName
                    }

                    val amountText = formatEditableAmount(data.expense.amount)
                    val activeMemberIds = data.members.map { it.userId }.toSet()
                    val selectedIds = data.participantUserIds.filter { it in activeMemberIds }.toSet()
                    val splitPreview = computeExpenseSplitPreview(
                        amountText = amountText,
                        members = data.members,
                        selectedIds = selectedIds
                    )

                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isReloading = false,
                            loadError = null,
                            householdName = data.householdName,
                            currentUserId = currentUserId,
                            payerName = payerName,
                            expectedVersion = data.expense.version,
                            title = data.expense.title,
                            amountText = amountText,
                            members = data.members,
                            selectedParticipantIds = selectedIds,
                            participantShares = splitPreview.sharesByUserId,
                            sharesTotalSummary = splitPreview.totalSummary,
                            titleError = null,
                            amountError = null,
                            participantsError = null,
                            firstInvalidField = null,
                            submitError = null,
                            isStaleConflict = false,
                            isPermanentError = false,
                            reloadedMessage = if (isConflictReload) RELOADED_LATEST_MESSAGE else null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        if (!isConflictReload) {
                            state.copy(
                                isLoading = false,
                                isReloading = false,
                                isPermanentError = isPermanentExpenseError(error),
                                loadError = friendlyLoadMessage(error)
                            )
                        } else if (isPermanentExpenseError(error)) {
                            state.copy(
                                isLoading = false,
                                isReloading = false,
                                isStaleConflict = false,
                                isPermanentError = true,
                                submitError = null,
                                loadError = friendlyLoadMessage(error)
                            )
                        } else {
                            state.copy(
                                isReloading = false,
                                isPermanentError = false,
                                submitError = "Couldn't reload the latest expense. Check your connection and try again."
                            )
                        }
                    }
                }
            )
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { current ->
            if (current.isSaving || current.isLoading || current.isReloading) return@update current
            current.copy(
                title = title,
                titleError = null,
                firstInvalidField = null,
                submitError = if (current.isStaleConflict || current.isPermanentError) {
                    current.submitError
                } else {
                    null
                }
            )
        }
    }

    fun onAmountChange(amountText: String) {
        _uiState.update { current ->
            if (current.isSaving || current.isLoading || current.isReloading) return@update current
            val splitPreview = computeExpenseSplitPreview(
                amountText = amountText,
                members = current.members,
                selectedIds = current.selectedParticipantIds
            )
            current.copy(
                amountText = amountText,
                amountError = null,
                firstInvalidField = null,
                submitError = if (current.isStaleConflict || current.isPermanentError) {
                    current.submitError
                } else {
                    null
                },
                participantShares = splitPreview.sharesByUserId,
                sharesTotalSummary = splitPreview.totalSummary
            )
        }
    }

    fun onSelectAllParticipants() {
        updateSelectedParticipants { current -> current.members.map { it.userId }.toSet() }
    }

    fun onClearParticipants() {
        updateSelectedParticipants { emptySet() }
    }

    fun onToggleParticipant(userId: String) {
        updateSelectedParticipants { current ->
            if (userId in current.selectedParticipantIds) {
                current.selectedParticipantIds - userId
            } else {
                current.selectedParticipantIds + userId
            }
        }
    }

    private inline fun updateSelectedParticipants(
        transform: (EditExpenseUiState) -> Set<String>
    ) {
        _uiState.update { current ->
            if (current.isSaving || current.isLoading || current.isReloading) return@update current
            val updatedIds = transform(current)
            val splitPreview = computeExpenseSplitPreview(
                amountText = current.amountText,
                members = current.members,
                selectedIds = updatedIds
            )
            current.copy(
                selectedParticipantIds = updatedIds,
                participantsError = null,
                firstInvalidField = null,
                submitError = if (current.isStaleConflict || current.isPermanentError) {
                    current.submitError
                } else {
                    null
                },
                participantShares = splitPreview.sharesByUserId,
                sharesTotalSummary = splitPreview.totalSummary
            )
        }
    }

    fun onSaveClick() {
        val state = _uiState.value
        if (
            state.isSaving ||
            state.isLoading ||
            state.isReloading ||
            state.isStaleConflict ||
            state.isPermanentError
        ) {
            return
        }

        val titleError = validateExpenseTitle(state.title)
        val amountResult = validateAndParseExpenseAmount(state.amountText)
        val amountError = amountResult.error
        val orderedParticipants = sortExpenseParticipants(
            members = state.members,
            selectedIds = state.selectedParticipantIds
        ).map { it.userId }
        val participantsError = if (orderedParticipants.isEmpty()) {
            "Select at least 1 participant"
        } else {
            null
        }

        if (titleError != null || amountError != null || participantsError != null) {
            val firstInvalidField = when {
                titleError != null -> ExpenseFormField.Title
                amountError != null -> ExpenseFormField.Amount
                else -> ExpenseFormField.Participants
            }
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    amountError = amountError,
                    participantsError = participantsError,
                    firstInvalidField = firstInvalidField,
                    submitError = null
                )
            }
            return
        }

        val parsedAmount = amountResult.value ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    firstInvalidField = null,
                    submitError = null,
                    isStaleConflict = false
                )
            }

            repository.editExpense(
                householdId = householdId,
                expenseId = expenseId,
                title = state.title.trim(),
                amount = parsedAmount,
                participantUserIds = orderedParticipants,
                expectedVersion = state.expectedVersion
            ).fold(
                onSuccess = { newVersion ->
                    _uiState.update {
                        it.copy(
                            expectedVersion = newVersion,
                            isSaving = false,
                            isStaleConflict = false,
                            submitError = null,
                            isSaved = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        if (error is ExpenseError.StaleEdit) {
                            it.copy(
                                isSaving = false,
                                isStaleConflict = true,
                                isPermanentError = false,
                                submitError = STALE_CONFLICT_MESSAGE
                            )
                        } else {
                            it.copy(
                                isSaving = false,
                                isStaleConflict = false,
                                isPermanentError = isPermanentExpenseError(error),
                                submitError = friendlySubmitMessage(error)
                            )
                        }
                    }
                }
            )
        }
    }

    private fun formatEditableAmount(amount: Double): String {
        if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) return ""
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    private fun isPermanentExpenseError(error: Throwable): Boolean {
        return error is ExpenseError.NotFound ||
            error is ExpenseError.NotMember ||
            error is ExpenseError.NotPayer
    }

    private fun friendlyLoadMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.NotMember ->
                "You are not an active member of this household."
            is ExpenseError.NotPayer ->
                "Only the member who paid for this expense can edit it."
            is ExpenseError.NotFound ->
                "This expense could not be found."
            is ExpenseError.Network ->
                "Couldn't load expense. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    private fun friendlySubmitMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.RepaymentLocked ->
                REPAYMENT_LOCKED_MESSAGE
            is ExpenseError.StaleEdit ->
                STALE_CONFLICT_MESSAGE
            is ExpenseError.NotMember ->
                "You are not an active member of this household."
            is ExpenseError.NotPayer ->
                "Only the member who paid for this expense can edit it."
            is ExpenseError.NotFound ->
                "This expense could not be found."
            is ExpenseError.InvalidTitle ->
                "Title must be between 1 and 100 characters."
            is ExpenseError.InvalidAmount ->
                "Enter a valid amount greater than 0 (max 2 decimals)."
            is ExpenseError.InvalidParticipants ->
                "Please select valid household members to split with."
            is ExpenseError.Network ->
                "Couldn't save changes. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    class Factory(
        private val householdId: String,
        private val expenseId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditExpenseViewModel(
                householdId = householdId,
                expenseId = expenseId
            ) as T
        }
    }

    private companion object {
        const val STALE_CONFLICT_MESSAGE =
            "Someone else updated this expense. Reload to see the latest."
        const val RELOADED_LATEST_MESSAGE =
            "Loaded the latest version."
        const val REPAYMENT_LOCKED_MESSAGE =
            "This expense has repayments in progress or already paid, so it can't be edited."
    }
}
