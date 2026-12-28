package com.softwarica.splitstay.viewmodel.repayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.RepaymentRepository
import com.softwarica.splitstay.repository.RepaymentRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class EditRepaymentViewModel(
    householdId: String,
    repaymentId: String,
    repository: RepaymentRepository,
    requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val coordinator = EditRepaymentCoordinator(
        householdId = householdId,
        repaymentId = repaymentId,
        repository = repository,
        requestIdGenerator = requestIdGenerator
    )

    private val _uiState = MutableStateFlow(EditRepaymentUiState(isLoading = true))
    val uiState: StateFlow<EditRepaymentUiState> = _uiState.asStateFlow()

    init {
        load(isConflictReload = false)
    }

    fun reload() {
        load(isConflictReload = _uiState.value.isStaleConflict)
    }

    private fun load(isConflictReload: Boolean) {
        _uiState.update { current ->
            if (isConflictReload) {
                current.copy(isReloading = true, submitError = null, reloadedMessage = null)
            } else {
                current.copy(isLoading = true, loadError = null, isPermanentError = false)
            }
        }

        viewModelScope.launch {
            val updated = coordinator.load(_uiState.value, isConflictReload = isConflictReload)
            _uiState.value = updated
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { current ->
            if (current.isSaving || current.isLoading || current.isReloading) return@update current
            current.copy(
                title = title,
                titleError = null,
                pendingRequestId = null,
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
            current.copy(
                amountText = amountText,
                amountError = null,
                pendingRequestId = null,
                submitError = if (current.isStaleConflict || current.isPermanentError) {
                    current.submitError
                } else {
                    null
                }
            )
        }
    }

    fun onSaveClick() {
        viewModelScope.launch {
            coordinator.save(_uiState.value) { nextState ->
                _uiState.value = nextState
            }
        }
    }

    class Factory(
        private val householdId: String,
        private val repaymentId: String,
        private val repository: RepaymentRepository = RepaymentRepositoryImpl(),
        private val requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditRepaymentViewModel(householdId, repaymentId, repository, requestIdGenerator) as T
    }
}
