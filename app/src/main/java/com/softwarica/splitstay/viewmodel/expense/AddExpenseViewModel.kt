package com.softwarica.splitstay.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.repository.ExpenseError
import com.softwarica.splitstay.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

/**
 * ViewModel for the Add Expense screen (US-019).
 */
class AddExpenseViewModel(
    private val householdId: String,
    private val repository: ExpenseRepository = ExpenseRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddExpenseUiState())
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()

    init {
        loadMembers()
    }

    fun retryLoad() {
        loadMembers()
    }

    private fun loadMembers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMembers = true, loadError = null) }

            repository.getHouseholdDetails(householdId).fold(
                onSuccess = { details ->
                    val currentUserId = repository.currentUserId()
                    val currentMember = details.members.firstOrNull { it.userId == currentUserId }
                    val payerName = currentMember?.name?.takeIf { it.isNotBlank() }
                        ?.let { "$it (You)" }
                        ?: "You"
                    val allMemberIds = details.members.map { it.userId }.toSet()

                    _uiState.update { current ->
                        current.copy(
                            isLoadingMembers = false,
                            loadError = null,
                            householdName = details.name,
                            currentUserId = currentUserId,
                            payerName = payerName,
                            members = details.members,
                            selectedParticipantIds = allMemberIds,
                            participantShares = computeSharePreview(
                                amountText = current.amountText,
                                members = details.members,
                                selectedIds = allMemberIds
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMembers = false,
                            loadError = friendlyLoadMessage(error)
                        )
                    }
                }
            )
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update {
            it.copy(
                title = title,
                titleError = null,
                submitError = null
            )
        }
    }

    fun onAmountChange(amountText: String) {
        _uiState.update { current ->
            current.copy(
                amountText = amountText,
                amountError = null,
                submitError = null,
                participantShares = computeSharePreview(
                    amountText = amountText,
                    members = current.members,
                    selectedIds = current.selectedParticipantIds
                )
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
        transform: (AddExpenseUiState) -> Set<String>
    ) {
        _uiState.update { current ->
            if (current.isSaving || current.isLoadingMembers) return@update current
            val updatedIds = transform(current)
            current.copy(
                selectedParticipantIds = updatedIds,
                participantsError = null,
                submitError = null,
                participantShares = computeSharePreview(
                    amountText = current.amountText,
                    members = current.members,
                    selectedIds = updatedIds
                )
            )
        }
    }

    fun onSaveClick() {
        val state = _uiState.value
        if (state.isSaving || state.isLoadingMembers) return

        val titleError = validateTitle(state.title)
        val amountResult = validateAndParseAmount(state.amountText)
        val amountError = amountResult.error
        val orderedParticipants = state.members
            .map { it.userId }
            .filter { it in state.selectedParticipantIds }
            .distinct()
        val participantsError = if (orderedParticipants.isEmpty()) {
            "Select at least 1 participant"
        } else {
            null
        }

        if (titleError != null || amountError != null || participantsError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    amountError = amountError,
                    participantsError = participantsError,
                    submitError = null
                )
            }
            return
        }

        val parsedAmount = amountResult.value ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, submitError = null) }

            repository.addExpense(
                householdId = householdId,
                title = state.title.trim(),
                amount = parsedAmount,
                participantUserIds = orderedParticipants
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            submitError = null,
                            isSaved = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            submitError = friendlySubmitMessage(error)
                        )
                    }
                }
            )
        }
    }

    private fun validateTitle(title: String): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Title is required"
            trimmed.length > 100 -> "Title must be 100 characters or fewer"
            else -> null
        }
    }

    private data class AmountValidation(val value: BigDecimal?, val error: String?)

    private fun validateAndParseAmount(amountText: String): AmountValidation {
        val trimmed = amountText.trim()
        if (trimmed.isEmpty()) {
            return AmountValidation(null, "Amount is required")
        }
        val parsed = try {
            BigDecimal(trimmed)
        } catch (_: NumberFormatException) {
            return AmountValidation(null, "Enter a valid amount")
        }
        if (parsed <= BigDecimal.ZERO) {
            return AmountValidation(null, "Amount must be greater than 0")
        }
        if (parsed.scale() > 2) {
            return AmountValidation(null, "Amount can have at most 2 decimal places")
        }
        if (parsed > MAX_AMOUNT) {
            return AmountValidation(null, "Amount exceeds the maximum allowed")
        }
        return AmountValidation(parsed, null)
    }

    /**
     * Computes exact equal shares in paisa (1/100 NPR), matching the server's `add_expense` RPC:
     * any rounding remainder is assigned to the first selected participant.
     */
    private fun computeSharePreview(
        amountText: String,
        members: List<HouseholdMember>,
        selectedIds: Set<String>
    ): Map<String, String> {
        val parsed = validateAndParseAmount(amountText).value
        val orderedSelected = members
            .filter { it.userId in selectedIds }
            .distinctBy { it.userId }

        if (parsed == null || orderedSelected.isEmpty()) {
            return members.associate { member ->
                member.userId to if (member.userId in selectedIds) "NPR 0.00" else "Not included"
            }
        }

        val totalPaisa = parsed.movePointRight(2).longValueExact()
        val count = orderedSelected.size.toLong()
        val basePaisa = totalPaisa / count
        val remainder = totalPaisa % count

        val selectedShares = orderedSelected.mapIndexed { index, member ->
            val sharePaisa = if (index == 0) basePaisa + remainder else basePaisa
            member.userId to formatNpr(sharePaisa)
        }.toMap()

        return members.associate { member ->
            member.userId to (selectedShares[member.userId] ?: "Not included")
        }
    }

    private fun formatNpr(paisa: Long): String {
        val rupees = paisa / 100
        val cents = paisa % 100
        return String.format(Locale.US, "NPR %d.%02d", rupees, cents)
    }

    private fun friendlyLoadMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.Network ->
                "Couldn't load household members. Check your connection and try again."
            is ExpenseError.NotMember ->
                "You are not a member of this household."
            else ->
                "Something went wrong. Try again."
        }
    }

    private fun friendlySubmitMessage(error: Throwable): String {
        return when (error) {
            is ExpenseError.NotMember ->
                "You are not a member of this household."
            is ExpenseError.InvalidAmount ->
                "Enter a valid amount greater than 0 (max 2 decimals)."
            is ExpenseError.InvalidParticipants ->
                "Please select valid household members to split with."
            is ExpenseError.Network ->
                "Couldn't save expense. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    class Factory(private val householdId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddExpenseViewModel(householdId = householdId) as T
        }
    }

    private companion object {
        val MAX_AMOUNT = BigDecimal("9999999999.99")
    }
}
