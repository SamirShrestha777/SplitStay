package com.softwarica.splitstay.viewmodel.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.ExpenseError
import com.softwarica.splitstay.repository.ExpenseRepository
import com.softwarica.splitstay.repository.ExpenseRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class DeleteExpenseViewModel(
    private val householdId: String,
    private val expenseId: String,
    private val repository: ExpenseRepository = ExpenseRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeleteExpenseUiState())
    val uiState: StateFlow<DeleteExpenseUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            repository.getExpenseForEdit(householdId, expenseId).fold(
                onSuccess = { data ->
                    val payer = data.members
                        .firstOrNull { it.userId == data.expense.paidBy }
                        ?.name
                        ?.takeIf { it.isNotBlank() }
                        ?: "You"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            title = data.expense.title.trim().ifEmpty { "Untitled expense" },
                            formattedAmount = String.format(
                                Locale.US, "NPR %,.2f", data.expense.amount
                            ),
                            payerName = payer,
                            participantCount = data.participantUserIds.size
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isLoading = false, loadError = error.toMessage())
                    }
                }
            )
        }
    }

    fun onDeleteClick() {
        val state = _uiState.value
        if (state.isDeleting || state.isLoading || state.loadError != null) return

        _uiState.update { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            repository.deleteExpense(householdId, expenseId).fold(
                onSuccess = {
                    _uiState.update { it.copy(isDeleting = false, isDeleted = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isDeleting = false, deleteError = error.toMessage())
                    }
                }
            )
        }
    }

    private fun Throwable.toMessage(): String = when (this) {
        ExpenseError.Network -> "No connection. Check your internet and try again."
        ExpenseError.NotPayer -> "Only the member who paid for this expense can delete it."
        ExpenseError.NotFound -> "This expense no longer exists."
        ExpenseError.NotMember -> "You don't have access to this expense."
        else -> "Something went wrong. Please try again."
    }

    class Factory(
        private val householdId: String,
        private val expenseId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeleteExpenseViewModel(householdId, expenseId) as T
        }
    }
}