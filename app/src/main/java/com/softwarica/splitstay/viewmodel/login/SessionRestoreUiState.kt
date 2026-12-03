package com.softwarica.splitstay.viewmodel.login

/**
 * Target destination after session restoration completes.
 */
sealed interface SessionRestoreDestination {
    data object Welcome : SessionRestoreDestination
    data object CreateHousehold : SessionRestoreDestination
    data class HouseholdDetails(val householdId: String) : SessionRestoreDestination
}

/**
 * UI state for splash/session restoration on app launch.
 */
data class SessionRestoreUiState(
    val isChecking: Boolean = true,
    val networkError: String? = null,
    val destination: SessionRestoreDestination? = null
)
