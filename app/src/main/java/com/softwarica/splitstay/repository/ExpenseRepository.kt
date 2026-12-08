package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.Expense
import com.softwarica.splitstay.model.ExpenseForEdit
import com.softwarica.splitstay.model.ExpenseHistoryItem
import com.softwarica.splitstay.model.ExpensePageResult
import com.softwarica.splitstay.model.ExpenseSplit
import com.softwarica.splitstay.model.HouseholdDetails
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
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

    /**
     * Minimal row shape from `profiles` containing only id and display name.
     */
    @Serializable
    private data class PayerProfileRow(
        val id: String = "",
        val name: String? = null
    )

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    /**
     * Fetches one page of expenses for [householdId], newest first (`created_at` DESC, then `id` DESC),
     * and resolves all distinct payer display names in a single `profiles` query selecting only `id, name`.
     */
    suspend fun getExpenseHistoryPage(
        householdId: String,
        offset: Int = 0,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<ExpensePageResult> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotMember)
            }
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            val safeOffset = offset.coerceAtLeast(0)
            val safePageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)

            // Fetch one extra row to determine whether more pages exist without a separate count query.
            val rawRows = client.postgrest["expense"]
                .select(
                    columns = Columns.raw("id, household_id, paid_by, title, amount, created_at")
                ) {
                    filter { eq("household_id", householdId) }
                    order(column = "created_at", order = Order.DESCENDING)
                    order(column = "id", order = Order.DESCENDING)
                    range(
                        from = safeOffset.toLong(),
                        to = (safeOffset + safePageSize).toLong()
                    )
                }
                .decodeList<Expense>()

            val hasMore = rawRows.size > safePageSize
            val pageRows = if (hasMore) rawRows.take(safePageSize) else rawRows

            val payerIds = pageRows.map { it.paidBy }.filter { it.isNotBlank() }.distinct()
            val payerNamesById: Map<String, String> = if (payerIds.isEmpty()) {
                emptyMap()
            } else {
                client.postgrest["profiles"]
                    .select(columns = Columns.raw("id, name")) {
                        filter { isIn("id", payerIds) }
                    }
                    .decodeList<PayerProfileRow>()
                    .associate { profile ->
                        profile.id to (profile.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown")
                    }
            }

            val items = pageRows.map { row ->
                ExpenseHistoryItem(
                    id = row.id,
                    householdId = row.householdId,
                    paidBy = row.paidBy,
                    payerName = payerNamesById[row.paidBy] ?: "Unknown",
                    title = row.title.trim().ifEmpty { "Untitled expense" },
                    amount = row.amount,
                    createdAt = row.createdAt
                )
            }

            Result.success(
                ExpensePageResult(
                    items = items,
                    hasMore = hasMore,
                    nextOffset = safeOffset + items.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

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
            val distinctParticipants = participantUserIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            if (distinctParticipants.isEmpty()) {
                return@withContext Result.failure(ExpenseError.InvalidParticipants)
            }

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
                        distinctParticipants.forEach { add(it) }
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

    /**
     * Fetches a single expense (including `version`), its existing `expense_split` participant
     * user IDs, and the current household members for editing.
     */
    suspend fun getExpenseForEdit(
        householdId: String,
        expenseId: String
    ): Result<ExpenseForEdit> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotMember)
            }
            if (expenseId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotFound)
            }

            val callerId = client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            val details = householdRepository.getHouseholdDetails(householdId).fold(
                onSuccess = { it },
                onFailure = { error ->
                    val mapped = when (error) {
                        is HouseholdDetailsError.Network -> ExpenseError.Network
                        is HouseholdDetailsError.NotAllowed,
                        is HouseholdDetailsError.NotMember,
                        is HouseholdDetailsError.NotFound -> ExpenseError.NotMember
                        else -> ExpenseError.Unknown
                    }
                    return@withContext Result.failure(mapped)
                }
            )

            if (details.members.none { it.userId == callerId }) {
                return@withContext Result.failure(ExpenseError.NotMember)
            }

            val expense = client.postgrest["expense"]
                .select(
                    columns = Columns.raw(
                        "id, household_id, paid_by, title, amount, created_at, version"
                    )
                ) {
                    filter {
                        eq("id", expenseId)
                        eq("household_id", householdId)
                    }
                    limit(1)
                }
                .decodeSingleOrNull<Expense>()
                ?: return@withContext Result.failure(ExpenseError.NotFound)

            if (expense.paidBy != callerId) {
                return@withContext Result.failure(ExpenseError.NotPayer)
            }

            val splitRows = client.postgrest["expense_split"]
                .select(columns = Columns.raw("expense_id, user_id, share")) {
                    filter { eq("expense_id", expenseId) }
                }
                .decodeList<ExpenseSplit>()

            val participantIds = splitRows
                .map { it.userId.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            Result.success(
                ExpenseForEdit(
                    expense = expense,
                    participantUserIds = participantIds,
                    members = details.members,
                    householdName = details.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    /**
     * Atomically updates an expense and replaces its `expense_split` rows via `edit_expense`.
     * Returns the updated `version` integer on success.
     */
    suspend fun editExpense(
        householdId: String,
        expenseId: String,
        title: String,
        amount: BigDecimal,
        participantUserIds: List<String>,
        expectedVersion: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val distinctParticipants = participantUserIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            if (distinctParticipants.isEmpty()) {
                return@withContext Result.failure(ExpenseError.InvalidParticipants)
            }

            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            val trimmedTitle = title.trim()
            val scaledAmount = amount.setScale(2, RoundingMode.HALF_UP)

            val newVersion = client.postgrest.rpc(
                function = "edit_expense",
                parameters = buildJsonObject {
                    put("eid", expenseId)
                    put("hid", householdId)
                    put("p_title", trimmedTitle)
                    put("p_amount", scaledAmount.toDouble())
                    put("participants", buildJsonArray {
                        distinctParticipants.forEach { add(it) }
                    })
                    put("expected_version", expectedVersion)
                }
            ).decodeAs<Int>()

            Result.success(newVersion)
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
                    "stale_edit" in msg -> ExpenseError.StaleEdit

                    "expense_not_found" in msg -> ExpenseError.NotFound

                    "not_payer" in msg -> ExpenseError.NotPayer

                    e.statusCode == 401 ||
                    "401" in msg ||
                    "jwt" in msg ||
                    "not_member" in msg ||
                    "permission" in msg ||
                    "policy" in msg ||
                    "denied" in msg ||
                    "403" in msg ||
                    "rls" in msg ||
                    e.statusCode == 403 -> ExpenseError.NotMember

                    "invalid_title" in msg -> ExpenseError.InvalidTitle

                    "invalid_amount" in msg -> ExpenseError.InvalidAmount

                    "invalid_participants" in msg -> ExpenseError.InvalidParticipants

                    else -> ExpenseError.Unknown
                }
            }

            else -> ExpenseError.Unknown
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 30
        private const val MAX_PAGE_SIZE = 50
    }
}
