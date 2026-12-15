package com.softwarica.splitstay.viewmodel.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.softwarica.splitstay.repository.JoinHouseholdRepo
import com.softwarica.splitstay.repository.JoinHouseholdRepoImpl
import com.softwarica.splitstay.repository.JoinedHousehold
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

data class JoinHouseholdUiState(
    val code: String = "",
    val codeError: String? = null,
    val isLoading: Boolean = false,
    val households: List<JoinedHousehold> = emptyList(),
    val isLoadingHouseholds: Boolean = true,
    val householdsError: String? = null
) {
    val isCodeError: Boolean get() = codeError != null
    val canSubmit: Boolean get() = code.isNotBlank() && !isLoading
}

sealed interface JoinHouseholdEvent {
    data class ShowMessage(val message: String) : JoinHouseholdEvent
    data class HouseholdJoined(val householdId: String) : JoinHouseholdEvent
}

class JoinHouseholdViewModel(
    private val repo: JoinHouseholdRepo
) : ViewModel() {

    private val _uiState = MutableStateFlow(JoinHouseholdUiState())
    val uiState: StateFlow<JoinHouseholdUiState> = _uiState.asStateFlow()

    // One-time events (toasts, navigation) so they are not replayed on rotation
    private val _events = Channel<JoinHouseholdEvent>(Channel.BUFFERED)
    val events: Flow<JoinHouseholdEvent> = _events.receiveAsFlow()

    init {
        loadHouseholds()
    }

    /** Loads the households the user already belongs to (also used as "Try again"). */
    fun loadHouseholds() {
        _uiState.update { it.copy(isLoadingHouseholds = true, householdsError = null) }
        repo.getMyHouseholds { success, message, households ->
            _uiState.update {
                if (success) {
                    it.copy(
                        isLoadingHouseholds = false,
                        households = households,
                        householdsError = null
                    )
                } else {
                    it.copy(isLoadingHouseholds = false, householdsError = message)
                }
            }
        }
    }

    fun onCodeChange(value: String) {
        // Invite codes look like KTM-1234: keep letters, digits and dashes, always uppercase.
        val cleaned = value
            .uppercase()
            .filter { it.isLetterOrDigit() || it == '-' }
            .take(20)
        _uiState.update { it.copy(code = cleaned, codeError = null) }
    }

    fun joinHousehold() {
        val current = _uiState.value
        if (current.isLoading) return

        val code = current.code.trim()
        val error = validateCode(code)
        if (error != null) {
            _uiState.update { it.copy(codeError = error) }
            return
        }

        _uiState.update { it.copy(isLoading = true, codeError = null) }

        repo.joinHousehold(code) { success, message, householdId ->
            _uiState.update { it.copy(isLoading = false) }
            if (success && householdId != null) {
                _events.trySend(JoinHouseholdEvent.HouseholdJoined(householdId))
            } else {
                _uiState.update { it.copy(codeError = message) }
            }
        }
    }

    private fun validateCode(code: String): String? = when {
        code.isEmpty() -> "Enter your invite code."
        code.length < 4 -> "That invite code looks too short."
        else -> null
    }
}

class JoinHouseholdViewModelFactory(
    private val repo: JoinHouseholdRepo = JoinHouseholdRepoImpl()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JoinHouseholdViewModel::class.java)) {
            return JoinHouseholdViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}