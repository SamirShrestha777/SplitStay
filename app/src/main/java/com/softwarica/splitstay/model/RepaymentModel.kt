package com.softwarica.splitstay.model

import com.softwarica.splitstay.repository.RepaymentError
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.IOException
import java.net.UnknownHostException

enum class RepaymentStatus { PENDING, AWAITING_APPROVAL, PAID, REJECTED }

/** Statuses still counted as owed. A rejection must not change either balance. */
val OUTSTANDING_REPAYMENT_STATUSES = listOf(
    RepaymentStatus.PENDING,
    RepaymentStatus.AWAITING_APPROVAL,
    RepaymentStatus.REJECTED
)

@Serializable
data class Repayment(
    val id: String = "",
    @SerialName("household_id") val householdId: String = "",
    @SerialName("expense_id") val expenseId: String? = null,
    val title: String = "",                       // e.g. "March rent"
    @SerialName("from_user_id") val fromUserId: String = "",   // person who owes
    @SerialName("from_name") val fromName: String = "",
    @SerialName("to_user_id") val toUserId: String = "",       // person who is owed
    @SerialName("to_name") val toName: String = "",
    val amount: Double = 0.0,
    val status: RepaymentStatus = RepaymentStatus.PENDING,
    @SerialName("request_id") val requestId: String? = null,
    val version: Int = 1,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("paid_at") val paidAt: Long? = null,
    @SerialName("last_reminded_at") val lastRemindedAt: Long? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null
)

fun mapRepaymentError(e: Exception): RepaymentError {
    return when {
        e is RepaymentError -> e

        e is HttpRequestException ||
            e is HttpRequestTimeoutException ||
            e is UnknownHostException ||
            e.cause is UnknownHostException ||
            e is IOException ||
            e.cause is IOException -> RepaymentError.Network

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
                "stale_edit" in msg -> RepaymentError.StaleEdit

                "not_recipient" in msg -> RepaymentError.NotRecipient

                "invalid_reason" in msg -> RepaymentError.InvalidReason

                "not_sender" in msg -> RepaymentError.NotSender

                "invalid_title" in msg -> RepaymentError.InvalidTitle

                "duplicate_request" in msg ||
                    ("23505" in msg && "request_id" in msg) -> RepaymentError.DuplicateRequest

                "already_processed" in msg ||
                    "invalid_status" in msg ||
                    "repayment_locked" in msg -> RepaymentError.AlreadyProcessed

                "repayment_not_found" in msg ||
                    "not_found" in msg -> RepaymentError.NotFound

                "invalid_amount" in msg -> RepaymentError.InvalidAmount

                "invalid_recipient" in msg ||
                    "self_payment" in msg -> RepaymentError.InvalidRecipient

                e.statusCode == 401 ||
                    "401" in msg ||
                    "jwt" in msg ||
                    "not_member" in msg ||
                    "permission" in msg ||
                    "policy" in msg ||
                    "denied" in msg ||
                    "403" in msg ||
                    "rls" in msg ||
                    e.statusCode == 403 -> RepaymentError.NotMember

                else -> RepaymentError.Unknown
            }
        }

        else -> RepaymentError.Unknown
    }
}