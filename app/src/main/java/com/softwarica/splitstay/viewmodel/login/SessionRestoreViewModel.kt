package com.softwarica.splitstay.viewmodel.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.repository.SessionRepository
import com.softwarica.splitstay.repository.SessionRestoreError
import com.softwarica.splitstay.repository.SessionRestoreOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel that waits for Supabase session restoration and resolves the initial screen route.
 */
class SessionRestoreViewModel(
    private val repository: SessionRepository = SessionRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionRestoreUiState())
    val uiState: StateFlow<SessionRestoreUiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun retry() {
        if (_uiState.value.isChecking) return
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChecking = true,
                    networkError = null,
                    destination = null
                )
            }

            repository.restoreSession().fold(
                onSuccess = { outcome ->
                    val destination = when (outcome) {
                        SessionRestoreOutcome.GoToWelcome ->
                            SessionRestoreDestination.Welcome
                        SessionRestoreOutcome.GoToCreateHousehold ->
                            SessionRestoreDestination.CreateHousehold
                        is SessionRestoreOutcome.GoToHouseholdDetails ->
                            SessionRestoreDestination.HouseholdDetails(outcome.householdId)
                    }
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            networkError = null,
                            destination = destination
                        )
                    }
                },
                onFailure = { error ->
                    when (error) {
                        is SessionRestoreError.Network -> {
                            _uiState.update {
                                it.copy(
                                    isChecking = false,
                                    networkError = "Couldn't load your household. Check your connection and try again.",
                                    destination = null
                                )
                            }
                        }

                        else -> {
                            _uiState.update {
                                it.copy(
                                    isChecking = false,
                                    networkError = null,
                                    destination = SessionRestoreDestination.Welcome
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}
