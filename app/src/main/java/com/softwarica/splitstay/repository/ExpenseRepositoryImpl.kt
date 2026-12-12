package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.Expense
import com.softwarica.splitstay.model.ExpenseDetail
import com.softwarica.splitstay.model.ExpenseForEdit
import com.softwarica.splitstay.model.ExpenseHistoryItem
import com.softwarica.splitstay.model.ExpensePageResult
import com.softwarica.splitstay.model.ExpenseSplit
import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.mapError
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.math.RoundingMode

class ExpenseRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val householdRepository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) : ExpenseRepository {

    @Serializable
    private data class PayerProfileRow(
        val id: String = "",
        val name: String? = null
    )

    override fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    override suspend fun getExpenseHistoryPage(
        householdId: String,
        offset: Int,
        pageSize: Int
    ): Result<ExpensePageResult> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotMember)
            }
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            val safeOffset = offset.coerceAtLeast(0)
            val safePageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)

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

    override suspend fun getHouseholdDetails(householdId: String): Result<HouseholdDetails> {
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

    override suspend fun addExpense(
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

            val expenseId = client.postgrest.rpc(
                function = "add_expense",
                parameters = buildJsonObject {
                    put("hid", householdId)
                    put("p_title", title.trim())
                    put("p_amount", amount.setScale(2, RoundingMode.HALF_UP).toDouble())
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

    override suspend fun getExpenseDetail(
        householdId: String,
        expenseId: String
    ): Result<ExpenseDetail> = withContext(Dispatchers.IO) {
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

            val splits = client.postgrest["expense_split"]
                .select(columns = Columns.raw("expense_id, user_id, share")) {
                    filter { eq("expense_id", expenseId) }
                }
                .decodeList<ExpenseSplit>()
                .mapNotNull { split ->
                    val uid = split.userId.trim()
                    if (uid.isEmpty()) null else split.copy(userId = uid)
                }

            val activeMemberIds = details.members.map { it.userId }.toSet()
            val missingProfileIds = buildSet {
                val payerId = expense.paidBy.trim()
                if (payerId.isNotEmpty() && payerId !in activeMemberIds) {
                    add(payerId)
                }
                splits.forEach { split ->
                    if (split.userId !in activeMemberIds) {
                        add(split.userId)
                    }
                }
            }.toList()

            val fallbackNamesById: Map<String, String> = if (missingProfileIds.isEmpty()) {
                emptyMap()
            } else {
                client.postgrest["profiles"]
                    .select(columns = Columns.raw("id, name")) {
                        filter { isIn("id", missingProfileIds) }
                    }
                    .decodeList<PayerProfileRow>()
                    .associate { profile ->
                        profile.id to (profile.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown")
                    }
            }

            Result.success(
                ExpenseDetail(
                    expense = expense,
                    splits = splits,
                    members = details.members,
                    fallbackNamesById = fallbackNamesById,
                    householdName = details.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    override suspend fun getExpenseForEdit(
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

            val participantIds = client.postgrest["expense_split"]
                .select(columns = Columns.raw("expense_id, user_id, share")) {
                    filter { eq("expense_id", expenseId) }
                }
                .decodeList<ExpenseSplit>()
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

    override suspend fun editExpense(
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

            val newVersion = client.postgrest.rpc(
                function = "edit_expense",
                parameters = buildJsonObject {
                    put("eid", expenseId)
                    put("hid", householdId)
                    put("p_title", title.trim())
                    put("p_amount", amount.setScale(2, RoundingMode.HALF_UP).toDouble())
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

    override suspend fun deleteExpense(
        householdId: String,
        expenseId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (householdId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotMember)
            }
            if (expenseId.isBlank()) {
                return@withContext Result.failure(ExpenseError.NotFound)
            }
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(ExpenseError.NotMember)

            client.postgrest.rpc(
                function = "delete_expense",
                parameters = buildJsonObject {
                    put("eid", expenseId)
                    put("hid", householdId)
                }
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    private companion object {
        const val MAX_PAGE_SIZE = 50
    }
}