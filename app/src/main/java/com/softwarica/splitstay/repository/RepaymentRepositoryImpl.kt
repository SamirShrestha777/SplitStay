package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class NameRow(
    val name: String? = null
)

class RepaymentRepositoryImpl(
    private val client: SupabaseClient = SupabaseClientProvider.client,
    private val notificationRepository: NotificationRepository =
        NotificationRepositoryImpl(client)
) : RepaymentRepository {

    override val currentUserId: String?
        get() = client.auth.currentUserOrNull()?.id

    override suspend fun getCurrentUserName(): Result<String> = runCatching {
        val user = client.auth.currentUserOrNull()
            ?: return@runCatching ""

        val fromProfile = client.postgrest.from("profiles")
            .select(columns = Columns.list("name")) {
                filter {
                    eq("id", user.id)
                }
            }
            .decodeSingleOrNull<NameRow>()
            ?.name
            ?.takeIf { it.isNotBlank() }

        fromProfile ?: user.email?.substringBefore("@").orEmpty()
    }

    override suspend fun getHouseholdName(
        householdId: String
    ): Result<String> = runCatching {
        client.postgrest.from("household")
            .select(columns = Columns.list("name")) {
                filter {
                    eq("id", householdId)
                }
            }
            .decodeSingle<NameRow>()
            .name
            .orEmpty()
    }

    override suspend fun getPendingRepayments(
        householdId: String
    ): Result<List<Repayment>> = runCatching {
        client.postgrest.from("repayments")
            .select {
                filter {
                    eq("household_id", householdId)
                    isIn(
                        "status",
                        listOf(
                            RepaymentStatus.PENDING.name,
                            RepaymentStatus.AWAITING_APPROVAL.name
                        )
                    )
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Repayment>()
    }

    // Notifications now live in NotificationRepository; these just delegate.
    override suspend fun getNotifications(): Result<List<AppNotification>> =
        notificationRepository.getNotifications()

    override suspend fun markNotificationsRead(): Result<Unit> =
        notificationRepository.markAllRead()

    override suspend fun markPaid(
        householdId: String,
        repaymentId: String
    ): Result<Unit> = rpcById("request_repayment_approval", repaymentId)

    override suspend fun remind(
        householdId: String,
        repaymentId: String
    ): Result<Unit> = rpcById("remind_repayment", repaymentId)

    override suspend fun approvePayment(
        repaymentId: String
    ): Result<Unit> = rpcById("approve_repayment_payment", repaymentId)

    override suspend fun declinePayment(
        repaymentId: String
    ): Result<Unit> = rpcById("decline_repayment_payment", repaymentId)

    private suspend fun rpcById(
        function: String,
        repaymentId: String
    ): Result<Unit> = runCatching {
        client.postgrest.rpc(
            function,
            buildJsonObject {
                put("p_repayment_id", repaymentId)
            }
        )

        Unit
    }
}