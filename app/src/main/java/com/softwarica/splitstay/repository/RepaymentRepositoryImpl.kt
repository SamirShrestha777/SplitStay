package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.model.OUTSTANDING_REPAYMENT_STATUSES
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.model.mapRepaymentError
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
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

    override suspend fun getCurrentUserName(): Result<String> = safeCall {
        val user = client.auth.currentUserOrNull()
            ?: return@safeCall ""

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
    ): Result<String> = safeCall {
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
    ): Result<List<Repayment>> = safeCall {
        client.postgrest.from("repayments")
            .select {
                filter {
                    eq("household_id", householdId)
                    isIn("status", OUTSTANDING_REPAYMENT_STATUSES.map { it.name })
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Repayment>()
    }

    override suspend fun getRepaymentHistory(
        householdId: String
    ): Result<List<Repayment>> {
        val me = currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (householdId.isBlank()) return Result.failure(RepaymentError.NotMember)

        return safeCall {
            client.postgrest.from("repayments")
                .select {
                    filter {
                        eq("household_id", householdId)
                        or {
                            eq("from_user_id", me)
                            eq("to_user_id", me)
                        }
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Repayment>()
        }
    }

    override suspend fun getRepaymentForEdit(
        householdId: String,
        repaymentId: String
    ): Result<Repayment> {
        val me = currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (householdId.isBlank()) return Result.failure(RepaymentError.NotMember)
        if (repaymentId.isBlank()) return Result.failure(RepaymentError.NotFound)

        val fetched = safeCall {
            client.postgrest.from("repayments")
                .select {
                    filter {
                        eq("id", repaymentId)
                        eq("household_id", householdId)
                    }
                }
                .decodeSingleOrNull<Repayment>()
        }

        val repayment = fetched.getOrElse { return Result.failure(it) }
            ?: return Result.failure(RepaymentError.NotFound)

        if (repayment.fromUserId != me) {
            return Result.failure(RepaymentError.NotSender)
        }
        if (repayment.status != RepaymentStatus.PENDING) {
            return Result.failure(RepaymentError.AlreadyProcessed)
        }
        return Result.success(repayment)
    }

    override suspend fun editPendingRepayment(
        householdId: String,
        repaymentId: String,
        title: String,
        amount: Double,
        expectedVersion: Int,
        requestId: String
    ): Result<Repayment> {
        currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (householdId.isBlank()) return Result.failure(RepaymentError.NotMember)
        if (repaymentId.isBlank()) return Result.failure(RepaymentError.NotFound)

        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty() || trimmedTitle.length > 100) {
            return Result.failure(RepaymentError.InvalidTitle)
        }
        if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            return Result.failure(RepaymentError.InvalidAmount)
        }
        if (expectedVersion < 1) {
            return Result.failure(RepaymentError.StaleEdit)
        }
        if (requestId.isBlank()) {
            return Result.failure(RepaymentError.Unknown)
        }

        val roundedAmount = java.math.BigDecimal.valueOf(amount)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .toDouble()

        return safeCall {
            client.postgrest.rpc(
                "edit_pending_repayment",
                buildJsonObject {
                    put("p_household_id", householdId)
                    put("p_repayment_id", repaymentId)
                    put("p_title", trimmedTitle)
                    put("p_amount", roundedAmount)
                    put("p_expected_version", expectedVersion)
                    put("p_request_id", requestId)
                }
            ).decodeSingle<Repayment>()
        }
    }

    override suspend fun getRepaymentRecipients(
        householdId: String
    ): Result<List<HouseholdMember>> {
        val me = currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (householdId.isBlank()) return Result.failure(RepaymentError.NotMember)

        val details = HouseholdDetailsRepository().getHouseholdDetails(householdId)
            .getOrElse { return Result.failure(RepaymentError.Unknown) }

        if (details.members.none { it.userId == me }) {
            return Result.failure(RepaymentError.NotMember)
        }
        return Result.success(details.members.filter { it.userId != me })
    }

    override suspend fun submitRepayment(
        householdId: String,
        toUserId: String,
        amount: Double,
        title: String,
        requestId: String
    ): Result<Repayment> {
        val me = currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (householdId.isBlank()) return Result.failure(RepaymentError.NotMember)
        if (toUserId.isBlank() || toUserId == me) return Result.failure(RepaymentError.InvalidRecipient)
        if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            return Result.failure(RepaymentError.InvalidAmount)
        }
        if (requestId.isBlank()) return Result.failure(RepaymentError.Unknown)

        return safeCall {
            client.postgrest.rpc(
                "create_repayment",
                buildJsonObject {
                    put("p_household_id", householdId)
                    put("p_to_user_id", toUserId)
                    put("p_amount", amount)
                    put("p_title", title.trim().ifEmpty { "Repayment" })
                    put("p_request_id", requestId)
                }
            ).decodeSingle<Repayment>()
        }
    }

    // Notifications now live in NotificationRepository; these just delegate.
    override suspend fun getNotifications(): Result<List<AppNotification>> =
        notificationRepository.getNotifications()

    override suspend fun markNotificationsRead(): Result<Unit> =
        notificationRepository.markAllRead()

    override suspend fun markPaid(
        householdId: String,
        repaymentId: String,
        requestId: String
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

    override suspend fun rejectRepayment(
        repaymentId: String,
        reason: String
    ): Result<Unit> {
        currentUserId ?: return Result.failure(RepaymentError.NotMember)
        if (repaymentId.isBlank()) return Result.failure(RepaymentError.NotFound)
        if (reason.isBlank()) return Result.failure(RepaymentError.InvalidReason)

        return safeCall {
            client.postgrest.rpc(
                "reject_repayment",
                buildJsonObject {
                    put("p_repayment_id", repaymentId)
                    put("p_reason", reason.trim())
                }
            )

            Unit
        }
    }

    private suspend fun rpcById(
        function: String,
        repaymentId: String
    ): Result<Unit> = safeCall {
        client.postgrest.rpc(
            function,
            buildJsonObject {
                put("p_repayment_id", repaymentId)
            }
        )

        Unit
    }

    private suspend inline fun <T> safeCall(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapRepaymentError(e))
        }
    }
}