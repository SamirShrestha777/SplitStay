package com.softwarica.splitstay.viewmodel.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.BudgetError
import com.softwarica.splitstay.repository.BudgetRepository
import com.softwarica.splitstay.repository.BudgetRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class BudgetFormUiState(
    val monthLabel: String,
    val isEdit: Boolean,
    val amountText: String = "",
    val amountError: String? = null,
    val formError: String? = null,
    val isSaving: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val isDone: Boolean = false
)

class BudgetFormViewModel(
    private val householdId: String,
    private val month: YearMonth,
    private val initialAmount: Double?,
    private val repository: BudgetRepository = BudgetRepositoryImpl()
) : ViewModel() {

    private val isEdit = initialAmount != null

    private val _uiState = MutableStateFlow(
        BudgetFormUiState(
            monthLabel = formatBudgetMonthLabel(month),
            isEdit = isEdit,
            amountText = initialAmount?.let { formatPlainAmount(it) }.orEmpty()
        )
    )
    val uiState: StateFlow<BudgetFormUiState> = _uiState.asStateFlow()

    fun onAmountChange(text: String) {
        _uiState.update { it.copy(amountText = text, amountError = null, formError = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val (value, error) = validateBudgetAmount(state.amountText)
        if (value == null) {
            _uiState.update { it.copy(amountError = error) }
            return
        }
        if (isEdit && value == initialAmount) {
            _uiState.update { it.copy(amountError = "Change the amount before saving") }
            return
        }

        _uiState.update { it.copy(isSaving = true, formError = null) }
        viewModelScope.launch {
            val result = if (isEdit) repository.updateBudget(householdId, month, value)
            else repository.createBudget(householdId, month, value)
            finish(result)
        }
    }

    fun requestDelete() = _uiState.update { it.copy(showDeleteConfirm = true) }

    fun dismissDelete() = _uiState.update { it.copy(showDeleteConfirm = false) }

    fun confirmDelete() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, showDeleteConfirm = false, formError = null) }
        viewModelScope.launch { finish(repository.deleteBudget(householdId, month)) }
    }

    private fun finish(result: Result<Unit>) {
        result.fold(
            onSuccess = { _uiState.update { it.copy(isSaving = false, isDone = true) } },
            onFailure = { t ->
                val msg = (t as? BudgetError ?: BudgetError.Unknown).toMessage()
                _uiState.update { it.copy(isSaving = false, formError = msg) }
            }
        )
    }

    private fun formatPlainAmount(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)

    class Factory(
        private val householdId: String,
        private val month: YearMonth,
        private val initialAmount: Double?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BudgetFormViewModel(householdId, month, initialAmount) as T
    }
}