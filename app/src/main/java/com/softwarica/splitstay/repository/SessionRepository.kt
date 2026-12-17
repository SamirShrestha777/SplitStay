package com.softwarica.splitstay.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface SessionRestoreOutcome {
    data object GoToWelcome : SessionRestoreOutcome
    data object GoToCreateHousehold : SessionRestoreOutcome
    data class GoToHouseholdDetails(val householdId: String) : SessionRestoreOutcome
}

sealed class SessionRestoreError : Exception() {
    class Network : SessionRestoreError()
    class InvalidSession : SessionRestoreError()
    class Unknown : SessionRestoreError()
}

class SessionRepository(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) {

    suspend fun restoreSession(): Result<SessionRestoreOutcome> = withContext(Dispatchers.IO) {
        try {
            val previousStatus = client.auth.sessionStatus.value
            if (previousStatus is SessionStatus.RefreshFailure) {
                if (!client.auth.loadFromStorage()) {
                    return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)
                }
            }

            val status = withTimeoutOrNull(15_000L) {
                if (previousStatus is SessionStatus.RefreshFailure) {
                    client.auth.sessionStatus.first {
                        it !is SessionStatus.Initializing && it !== previousStatus
                    }
                } else {
                    client.auth.sessionStatus.first { it !is SessionStatus.Initializing }
                }
            } ?: return@withContext Result.failure(SessionRestoreError.Network())

            when (status) {
                is SessionStatus.Authenticated -> Unit
                is SessionStatus.RefreshFailure ->
                    return@withContext Result.failure(SessionRestoreError.Network())
                else ->
                    return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)
            }

            val user = status.session.user
                ?: client.auth.currentUserOrNull()
                ?: runCatching { client.auth.retrieveUserForCurrentSession(updateSession = true) }
                    .getOrNull()

            // No user, or email not confirmed yet -> Welcome (Verify email flow finishes there).
            if (user == null || user.id.isBlank() || user.emailConfirmedAt == null) {
                return@withContext Result.success(SessionRestoreOutcome.GoToWelcome)
            }

            householdRepository.getMostRecentHouseholdId(user.id).fold(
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
                            Result.failure(SessionRestoreError.Network())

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