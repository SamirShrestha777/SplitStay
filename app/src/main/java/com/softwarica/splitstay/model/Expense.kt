package com.softwarica.splitstay.model

import com.softwarica.splitstay.repository.ExpenseError
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.IOException
import java.net.UnknownHostException

@Serializable
data class Expense(
    val id: String = "",
    @SerialName("household_id") val householdId: String = "",
    @SerialName("paid_by") val paidBy: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    @SerialName("created_at") val createdAt: String = "",
    val version: Int = 1
)

@Serializable
data class ExpenseSplit(
    @SerialName("expense_id") val expenseId: String = "",
    @SerialName("user_id") val userId: String = "",
    val share: Double = 0.0
)

data class ExpenseHistoryItem(
    val id: String,
    val householdId: String,
    val paidBy: String,
    val payerName: String,
    val title: String,
    val amount: Double,
    val createdAt: String
)

data class ExpensePageResult(
    val items: List<ExpenseHistoryItem>,
    val hasMore: Boolean,
    val nextOffset: Int
)

data class ExpenseForEdit(
    val expense: Expense,
    val participantUserIds: List<String>,
    val members: List<HouseholdMember>,
    val householdName: String = ""
)

data class ExpenseDetail(
    val expense: Expense,
    val splits: List<ExpenseSplit>,
    val members: List<HouseholdMember>,
    val fallbackNamesById: Map<String, String> = emptyMap(),
    val householdName: String = ""
)

fun mapError(e: Exception): ExpenseError {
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
                "repayment_locked" in msg -> ExpenseError.RepaymentLocked
                "stale_edit" in msg -> ExpenseError.StaleEdit
                "expense_not_found" in msg -> ExpenseError.NotFound
                "not_payer" in msg -> ExpenseError.NotPayer
                "invalid_title" in msg ||
                        "expense_title_check" in msg ||
                        ("check constraint" in msg && "title" in msg) -> ExpenseError.InvalidTitle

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

                "invalid_amount" in msg -> ExpenseError.InvalidAmount
                "invalid_participants" in msg -> ExpenseError.InvalidParticipants
                else -> ExpenseError.Unknown
            }
        }

        else -> ExpenseError.Unknown
    }
}