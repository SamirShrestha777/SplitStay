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
            if (householdId.isBlank()) {
                return@withContext Result.failure(BudgetError.NotMember)
            }
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(BudgetError.NotMember)

            val firstDayOfMonth = month.atDay(1).toString()

            val result = client.postgrest.rpc(
                function = "get_household_budget_summary",
                parameters = buildJsonObject {
                    put("p_household_id", householdId)
                    put("p_month", firstDayOfMonth)
                }
            )

            val row = if (result.data.trimStart().startsWith("{")) {
                result.decodeAsOrNull<BudgetSummaryRow>()
            } else {
                result.decodeSingleOrNull<BudgetSummaryRow>()
            } ?: return@withContext Result.failure(BudgetError.Unknown)

            val parsedMonth = parseBudgetMonth(row.budgetMonth, fallback = month)

            Result.success(
                BudgetSummary(
                    month = parsedMonth,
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

    private fun parseBudgetMonth(raw: String, fallback: YearMonth): YearMonth {
        val trimmed = raw.trim()
        if (trimmed.length < 7) return fallback
        return runCatching { YearMonth.parse(trimmed.take(7)) }.getOrDefault(fallback)
    }

    private fun mapError(e: Exception): BudgetError {
        return when {
            e is HttpRequestException ||
                e is HttpRequestTimeoutException ||
                e is UnknownHostException ||
                e.cause is UnknownHostException ||
                e is IOException ||
                e.cause is IOException -> BudgetError.Network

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
                        "not a member" in msg -> BudgetError.NotMember

                    e.statusCode == 401 ||
                        e.statusCode == 403 ||
                        "401" in msg ||
                        "403" in msg ||
                        "jwt" in msg ||
                        "permission" in msg ||
                        "policy" in msg ||
                        "denied" in msg ||
                        "rls" in msg -> BudgetError.PermissionDenied

                    else -> BudgetError.Unknown
                }
            }

            else -> BudgetError.Unknown
        }
    }
}
