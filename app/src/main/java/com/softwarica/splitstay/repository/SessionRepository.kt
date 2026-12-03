package com.softwarica.splitstay.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Navigation outcome produced by [SessionRepository.restoreSession].
 */
sealed interface SessionRestoreOutcome {
    data object GoToWelcome : SessionRestoreOutcome
    data object GoToCreateHousehold : SessionRestoreOutcome
    data class GoToHouseholdDetails(val householdId: String) : SessionRestoreOutcome
}

/**
 * Typed errors for session restoration and household lookup.
 */
sealed class SessionRestoreError : Exception() {
    data object Network : SessionRestoreError()
    data object InvalidSession : SessionRestoreError()
    data object Unknown : SessionRestoreError()
}

/**
 * Repository responsible for waiting on Supabase session initialization and
 * determining the user's landing route (most recently joined household or household setup).
 */
class SessionRepository(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) {

    /**
     * Waits for [Auth.sessionStatus] to finish [SessionStatus.Initializing], then resolves the
     * target route. Expired/invalid sessions or unexpected errors fall back safely to Welcome;
     * network failures during household lookup return [SessionRestoreError.Network] so the UI can retry.
     */
    suspend fun restoreSession(): Result<SessionRestoreOutcome> = withContext(Dispatchers.IO) {
        try {
            val status = withTimeoutOrNull(15_000L) {
                client.auth.sessionStatus.first { it !is SessionStatus.Initializing }
            } ?: return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)

            if (status !is SessionStatus.Authenticated) {
                return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)
            }

            val userId = status.session.user?.id ?: client.auth.currentUserOrNull()?.id
            if (userId.isNullOrBlank()) {
                return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)
            }

            householdRepository.getMostRecentHouseholdId(userId).fold(
                onSuccess = { householdId ->
                    if (householdId != null) {
                        Result.success(SessionRestoreOutcome.GoToHouseholdDetails(householdId))
                    } else {
                        Result.success(SessionRestoreOutcome.GoToCreateHousehold)
                    }
                },
                onFailure = { error ->
                    when (error) {
                        is HouseholdDetailsError.Network ->
                            Result.failure(SessionRestoreError.Network)

                        is HouseholdDetailsError.SessionInvalid -> {
                            runCatching { client.auth.signOut() }
                            Result.success(SessionRestoreOutcome.GoToWelcome)
                        }

                        else -> Result.success(SessionRestoreOutcome.GoToWelcome)
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(SessionRestoreOutcome.GoToWelcome)
        }
    }
}
