package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.HouseholdDetails
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.UnknownHostException

/**
 * Repository for adding shared expenses via Supabase Postgrest RPC.
 * Uses the shared [SupabaseClientProvider.client] and [HouseholdDetailsRepository].
 */
class ExpenseRepository(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) {

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    /**
     * Loads household details (including member names) for the Add Expense screen.
     */
    suspend fun getHouseholdDetails(householdId: String): Result<HouseholdDetails> {
        return householdRepository.getHouseholdDetails(householdId).fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val mapped = when (error) {
                    is HouseholdDetailsError.Network -> ExpenseError.Network
                    is HouseholdDetailsError.NotAllowed,
                    is HouseholdDetailsError.NotMember -> ExpenseError.NotMember
                    else -> ExpenseError.Unknown
                }
                Result.failure(mapped)
            }
        )
    }

    /**
     * Creates a shared expense and equal split rows via the `add_expense` RPC.
     * Returns the newly created expense UUID on success.
     */
    suspend fun addExpense(
        householdId: String,
        title: String,
        amount: BigDecimal,
        participantUserIds: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            val trimmedTitle = title.trim()
            val scaledAmount = amount.setScale(2, RoundingMode.HALF_UP)

            val expenseId = client.postgrest.rpc(
                function = "add_expense",
                parameters = buildJsonObject {
                    put("hid", householdId)
                    put("p_title", trimmedTitle)
                    put("p_amount", scaledAmount.toDouble())
                    put("participants", buildJsonArray {
                        participantUserIds.forEach { add(it) }
                    })
                }
            ).decodeAs<String>()

            if (expenseId.isBlank()) {
                return@withContext Result.failure(ExpenseError.Unknown)
            }

            Result.success(expenseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    private fun mapError(e: Exception): ExpenseError {
        return when {
            e is HttpRequestException ||
            e is HttpRequestTimeoutException ||
            e is UnknownHostException ||
            e.cause is UnknownHostException ||
            e is IOException ||
            e.cause is IOException -> ExpenseError.Network

            e is RestException -> {
                val msg = buildString {
                    append(e.message.orEmpty())
                    append(' ')
                    append(e.error)
                    append(' ')
                    append(e.description.orEmpty())
                    if (e is PostgrestRestException) {
                        append(' ')
                        append(e.hint.orEmpty())
                        append(' ')
                        append(e.details?.toString().orEmpty())
                    }
                }.lowercase()

                when {
                    "not_member" in msg ||
                    "permission" in msg ||
                    "policy" in msg ||
                    "denied" in msg ||
                    "403" in msg ||
                    "rls" in msg ||
                    e.statusCode == 403 -> ExpenseError.NotMember

                    "invalid_amount" in msg -> ExpenseError.InvalidAmount

                    "invalid_participants" in msg -> ExpenseError.InvalidParticipants

                    else -> ExpenseError.Unknown
                }
            }

            else -> ExpenseError.Unknown
        }
    }
}
