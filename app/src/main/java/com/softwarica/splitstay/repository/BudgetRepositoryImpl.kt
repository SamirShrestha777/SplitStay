package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.BudgetSummary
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.UnknownHostException
import java.time.YearMonth

class BudgetRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client
) : BudgetRepository {

    @Serializable
    private data class BudgetSummaryRow(
        @SerialName("budget_month") val budgetMonth: String = "",
        @SerialName("amount_limit") val amountLimit: Double? = null,
        val spent: Double = 0.0
    )

    override suspend fun getMonthSummary(
        householdId: String,
        month: YearMonth
    ): Result<BudgetSummary> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) return@withContext Result.failure(BudgetError.NotMember)
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(BudgetError.NotMember)

            val result = client.postgrest.rpc(
                function = "get_household_budget_summary",
                parameters = buildJsonObject {
                    put("p_household_id", householdId)
                    put("p_month", month.atDay(1).toString())
                }
            )

            val row = if (result.data.trimStart().startsWith("{")) {
                result.decodeAsOrNull<BudgetSummaryRow>()
            } else {
                result.decodeSingleOrNull<BudgetSummaryRow>()
            } ?: return@withContext Result.failure(BudgetError.Unknown)

            Result.success(
                BudgetSummary(
                    month = parseBudgetMonth(row.budgetMonth, fallback = month),
                    amountLimit = row.amountLimit,
                    spent = row.spent
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    override suspend fun createBudget(householdId: String, month: YearMonth, amountLimit: Double) =
        writeRpc("create_household_budget", householdId, month, amountLimit)

    override suspend fun updateBudget(householdId: String, month: YearMonth, amountLimit: Double) =
        writeRpc("update_household_budget", householdId, month, amountLimit)

    override suspend fun deleteBudget(householdId: String, month: YearMonth) =
        writeRpc("delete_household_budget", householdId, month, null)

    private suspend fun writeRpc(
        function: String,
        householdId: String,
        month: YearMonth,
        amount: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) return@withContext Result.failure(BudgetError.NotMember)
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(BudgetError.NotMember)

            client.postgrest.rpc(
                function = function,
                parameters = buildJsonObject {
                    put("p_household_id", householdId)
                    put("p_month", month.atDay(1).toString())
                    if (amount != null) put("p_amount", amount)
                }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    private fun parseBudgetMonth(raw: String, fallback: YearMonth): YearMonth {
        val trimmed = raw.trim()
        if (trimmed.length < 7) return fallback
        return runCatching { YearMonth.parse(trimmed.take(7)) }.getOrDefault(fallback)
    }

    private fun mapError(e: Exception): BudgetError = when {
        e is HttpRequestException ||
                e is HttpRequestTimeoutException ||
                e is UnknownHostException ||
                e.cause is UnknownHostException ||
                e is IOException ||
                e.cause is IOException -> BudgetError.Network

        e is RestException -> {
            val msg = buildString {
                append(e.message.orEmpty()).append(' ')
                append(e.error).append(' ')
                append(e.description.orEmpty())
                if (e is PostgrestRestException) {
                    append(' ').append(e.hint.orEmpty())
                    append(' ').append(e.details?.toString().orEmpty())
                }
            }.lowercase()

            when {
                "not_owner" in msg -> BudgetError.NotOwner
                "budget_exists" in msg -> BudgetError.AlreadyExists
                "invalid_amount" in msg -> BudgetError.InvalidAmount
                "budget_not_found" in msg -> BudgetError.NotFound
                "not_member" in msg || "not a member" in msg -> BudgetError.NotMember
                e.statusCode == 401 || e.statusCode == 403 ||
                        "jwt expired" in msg ||
                        "permission denied" in msg ||
                        "row-level security" in msg -> BudgetError.PermissionDenied
                else -> BudgetError.Unknown
            }
        }

        else -> BudgetError.Unknown
    }
}