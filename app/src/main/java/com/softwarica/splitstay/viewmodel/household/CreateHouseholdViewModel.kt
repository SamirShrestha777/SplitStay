package com.softwarica.splitstay.viewmodel.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.softwarica.splitstay.repository.CreateHouseholdRepo
import com.softwarica.splitstay.repository.CreateHouseholdRepoImpl
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

data class CreateHouseholdUiState(
    val name: String = "",
    val inviteCode: String = "",
    val nameError: String? = null,
    val isLoading: Boolean = false
) {
    val isNameError: Boolean get() = nameError != null
    val canSubmit: Boolean get() = name.isNotBlank() && !isLoading
}

sealed interface CreateHouseholdEvent {
    data class ShowMessage(val message: String) : CreateHouseholdEvent
    data class HouseholdCreated(val householdId: String) : CreateHouseholdEvent
}

class CreateHouseholdViewModel(
    private val repo: CreateHouseholdRepo
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateHouseholdUiState(inviteCode = generateInviteCode()))
    val uiState: StateFlow<CreateHouseholdUiState> = _uiState.asStateFlow()

    // One-time events (toasts, navigation) so they are not replayed on rotation
    private val _events = Channel<CreateHouseholdEvent>(Channel.BUFFERED)
    val events: Flow<CreateHouseholdEvent> = _events.receiveAsFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onCopyInviteCode() {
        _events.trySend(CreateHouseholdEvent.ShowMessage("Invite code copied"))
    }

    fun createHousehold() {
        val current = _uiState.value
        if (current.isLoading) return

        val error = validateName(current.name.trim())
        if (error != null) {
            _uiState.update { it.copy(nameError = error) }
            return
        }

        _uiState.update { it.copy(isLoading = true) }

        repo.createHousehold(current.name.trim(), current.inviteCode) { success, message, household ->
            _uiState.update { it.copy(isLoading = false) }
            if (success && household != null) {
                _events.trySend(CreateHouseholdEvent.HouseholdCreated(household.id))
            } else {
                // A taken invite code is the only retryable collision, so roll a new one
                _uiState.update { it.copy(inviteCode = generateInviteCode()) }
                _events.trySend(CreateHouseholdEvent.ShowMessage(message))
            }
        }
    }

    private fun validateName(name: String): String? = when {
        name.isEmpty() -> "Household name is required."
        name.length > 50 -> "Name must be 50 characters or less."
        else -> null
    }

    private fun generateInviteCode(): String = "KTM-${(1000..9999).random()}"
}

class CreateHouseholdViewModelFactory(
    private val repo: CreateHouseholdRepo = CreateHouseholdRepoImpl()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CreateHouseholdViewModel::class.java)) {
            return CreateHouseholdViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}