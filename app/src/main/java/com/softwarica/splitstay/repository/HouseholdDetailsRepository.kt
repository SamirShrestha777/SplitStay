package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.UnknownHostException

/**
 * Repository for fetching and updating household details via Supabase Postgrest.
 * Uses the shared [SupabaseClientProvider.client].
 */
class HouseholdDetailsRepository {

    private val client get() = SupabaseClientProvider.client

    /**
     * Row shape returned by the `household` table.
     */
    @Serializable
    private data class HouseholdRow(
        val id: String = "",
        val name: String = "",
        @SerialName("invite_code") val inviteCode: String = "",
        @SerialName("created_by") val createdBy: String = "",
        @SerialName("created_at") val createdAt: String = ""
    )

    /**
     * Row shape returned by the `household_member` table (composite PK: household_id, user_id).
     */
    @Serializable
    private data class MemberRow(
        @SerialName("household_id") val householdId: String = "",
        @SerialName("user_id") val userId: String = "",
        val role: String = "member",
        @SerialName("joined_at") val joinedAt: String = ""
    )

    /**
     * Minimal row shape returned by the `profiles` table for member display names.
     */
    @Serializable
    private data class ProfileRow(
        val id: String = "",
        val name: String? = null
    )

    /**
     * Minimal row shape for querying the user's most recent household membership.
     */
    @Serializable
    private data class RecentMembershipRow(
        @SerialName("household_id") val householdId: String = "",
        @SerialName("joined_at") val joinedAt: String = ""
    )

    /**
     * Returns the most recently joined household ID for [userId], or null if they belong to none.
     */
    suspend fun getMostRecentHouseholdId(userId: String): Result<String?> =
        withContext(Dispatchers.IO) {
            try {
                if (userId.isBlank()) {
                    return@withContext Result.failure(HouseholdDetailsError.SessionInvalid)
                }

                val row = client.postgrest["household_member"]
                    .select(columns = Columns.raw("household_id, joined_at")) {
                        filter { eq("user_id", userId) }
                        order(column = "joined_at", order = Order.DESCENDING)
                        limit(1)
                    }
                    .decodeSingleOrNull<RecentMembershipRow>()

                Result.success(row?.householdId?.takeIf { it.isNotBlank() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(mapError(e))
            }
        }

    /**
     * Fetches a household, its members, and their profile display names.
     */
    suspend fun getHouseholdDetails(householdId: String): Result<HouseholdDetails> =
        withContext(Dispatchers.IO) {
            try {

                val householdRow = client.postgrest["household"]
                    .select(
                        columns = Columns.raw("id, name, invite_code, created_by, created_at")
                    ) {
                        filter { eq("id", householdId) }
                        limit(1)
                    }
                    .decodeSingleOrNull<HouseholdRow>()
                    ?: return@withContext Result.failure(HouseholdDetailsError.NotFound)

                val memberRows = client.postgrest["household_member"]
                    .select(
                        columns = Columns.raw("household_id, user_id, role, joined_at")
                    ) {
                        filter { eq("household_id", householdId) }
                        order(column = "joined_at", order = Order.ASCENDING)
                    }
                    .decodeList<MemberRow>()

                val userIds = memberRows.map { it.userId }.filter { it.isNotBlank() }.distinct()
                val namesByUserId: Map<String, String> = if (userIds.isEmpty()) {
                    emptyMap()
                } else {
                    client.postgrest["profiles"]
                        .select(columns = Columns.raw("id, name")) {
                            filter { isIn("id", userIds) }
                        }
                        .decodeList<ProfileRow>()
                        .associate { profile ->
                            profile.id to (profile.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown")
                        }
                }

                val sortedMembers = memberRows
                    .map { m ->
                        HouseholdMember(
                            householdId = m.householdId,
                            userId = m.userId,
                            role = m.role,
                            joinedAt = m.joinedAt,
                            name = namesByUserId[m.userId] ?: "Unknown"
                        )
                    }
                    .sortedWith(
                        compareBy<HouseholdMember>(
                            { !(it.userId == householdRow.createdBy || it.role.equals("owner", ignoreCase = true)) },
                            { it.joinedAt }
                        )
                    )

                val details = HouseholdDetails(
                    id = householdRow.id,
                    name = householdRow.name,
                    inviteCode = householdRow.inviteCode,
                    createdBy = householdRow.createdBy,
                    createdAt = householdRow.createdAt,
                    members = sortedMembers
                )
                Result.success(details)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(mapError(e))
            }
        }

    /**
     * Updates the household's name. Only the creator/owner should call this;
     * RLS on the server enforces it too.
     */
    suspend fun updateHouseholdDetails(
        householdId: String,
        name: String
    ): Result<HouseholdDetails> = withContext(Dispatchers.IO) {
        try {
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(HouseholdDetailsError.NotAllowed)

            val trimmedName = name.trim()

            val updatedRows = client.postgrest["household"].update(
                {
                    set("name", trimmedName)
                }
            ) {
                select(columns = Columns.raw("id"))
                filter {
                    eq("id", householdId)
                }
            }.decodeList<IdOnly>()

            if (updatedRows.size != 1) {
                return@withContext Result.failure(HouseholdDetailsError.NotAllowed)
            }

            // Re-fetch to return the updated details including members
            getHouseholdDetails(updatedRows.first().id)
                .getOrElse { return@withContext Result.failure(it) }
                .let { Result.success(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    /**
     * Returns the user id of the currently logged-in user, or null.
     */
    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    /**
     * Deletes a household (owner only). Verifies that a row was actually deleted
     * so that an RLS silent no-op is detected.
     */
    suspend fun deleteHousehold(householdId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val currentUserId = client.auth.currentUserOrNull()?.id
                    ?: return@withContext Result.failure(HouseholdDetailsError.NotAllowed)

                // Delete the household row (RLS also enforces created_by = auth.uid())
                val deletedRows = client.postgrest["household"].delete {
                    select(columns = Columns.raw("id"))
                    filter {
                        eq("id", householdId)
                        eq("created_by", currentUserId)
                    }
                }.decodeList<IdOnly>()

                // Verify a row was actually deleted (RLS can silently delete 0 rows)
                val stillExists = client.postgrest["household"]
                    .select(columns = Columns.raw("id")) {
                        filter { eq("id", householdId) }
                        limit(1)
                    }
                    .decodeSingleOrNull<IdOnly>()

                if (stillExists != null) {
                    return@withContext Result.failure(HouseholdDetailsError.NotAllowed)
                }

                if (deletedRows.isEmpty()) {
                    return@withContext Result.failure(HouseholdDetailsError.NotFound)
                }

                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(mapError(e))
            }
        }

    /**
     * Removes a settled member from a household via the `remove_settled_member` RPC (admin only).
     * All authorization and settlement checks are enforced on the server.
     */
    suspend fun removeMember(
        householdId: String,
        memberUserId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(HouseholdDetailsError.NotAllowed)

            client.postgrest.rpc(
                function = "remove_settled_member",
                parameters = buildJsonObject {
                    put("hid", householdId)
                    put("uid", memberUserId)
                }
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    /**
     * Transfers household administration (ownership) to another member via the
     * `transfer_household_admin` RPC (owner only), then verifies `household.created_by` updated.
     */
    suspend fun transferAdmin(
        householdId: String,
        newOwnerUserId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            client.auth.currentUserOrNull()?.id
                ?: return@withContext Result.failure(HouseholdDetailsError.NotAllowed)

            client.postgrest.rpc(
                function = "transfer_household_admin",
                parameters = buildJsonObject {
                    put("hid", householdId)
                    put("new_owner", newOwnerUserId)
                }
            )

            // Verify that household.created_by now points to the new owner
            val updated = client.postgrest["household"]
                .select(columns = Columns.raw("created_by")) {
                    filter { eq("id", householdId) }
                    limit(1)
                }
                .decodeSingleOrNull<CreatedByOnly>()
                ?: return@withContext Result.failure(HouseholdDetailsError.NotFound)

            if (updated.createdBy != newOwnerUserId) {
                return@withContext Result.failure(HouseholdDetailsError.NotAllowed)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapError(e))
        }
    }

    /**
     * Leaves a settled household via the `leave_household` RPC (non-owner members only),
     * then verifies that the caller's `household_member` row was removed.
     */
    suspend fun leaveHousehold(householdId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val currentUserId = client.auth.currentUserOrNull()?.id
                    ?: return@withContext Result.failure(HouseholdDetailsError.NotMember)

                client.postgrest.rpc(
                    function = "leave_household",
                    parameters = buildJsonObject {
                        put("hid", householdId)
                    }
                )

                // Verify that the caller's membership row is actually gone
                val stillMember = client.postgrest["household_member"]
                    .select(columns = Columns.raw("user_id")) {
                        filter {
                            eq("household_id", householdId)
                            eq("user_id", currentUserId)
                        }
                        limit(1)
                    }
                    .decodeSingleOrNull<UserIdOnly>()

                if (stillMember != null) {
                    return@withContext Result.failure(HouseholdDetailsError.NotAllowed)
                }

                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(mapError(e))
            }
        }

    /**
     * Generates and persists a fresh invite code via the `renew_invite_code` RPC (owner only).
     * Returns the new invite code on success.
     */
    suspend fun renewInviteCode(householdId: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                client.auth.currentUserOrNull()?.id
                    ?: return@withContext Result.failure(HouseholdDetailsError.NotAllowed)

                val newCode = client.postgrest.rpc(
                    function = "renew_invite_code",
                    parameters = buildJsonObject {
                        put("hid", householdId)
                    }
                ).decodeAs<String>()

                if (newCode.isBlank()) {
                    return@withContext Result.failure(HouseholdDetailsError.Unknown)
                }

                Result.success(newCode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(mapError(e))
            }
        }

    /**
     * Minimal row shape used only for existence checks.
     */
    @Serializable
    private data class IdOnly(val id: String = "")

    /**
     * Minimal row shape used to verify ownership transfer on `household`.
     */
    @Serializable
    private data class CreatedByOnly(@SerialName("created_by") val createdBy: String = "")

    /**
     * Minimal row shape used to verify membership removal on `household_member`.
     */
    @Serializable
    private data class UserIdOnly(@SerialName("user_id") val userId: String = "")

    // ── Error mapping ──────────────────────────────────────────────────────────

    private fun mapError(e: Exception): HouseholdDetailsError {
        return when {
            e is HttpRequestException ||
            e is HttpRequestTimeoutException ||
            e is UnknownHostException ||
            e.cause is UnknownHostException ||
            e is IOException ||
            e.cause is IOException -> HouseholdDetailsError.Network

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
                    e.statusCode == 401 ||
                    "jwt" in msg ||
                    "session_not_found" in msg ||
                    "invalid refresh token" in msg -> HouseholdDetailsError.SessionInvalid

                    "owner_cannot_leave" in msg -> HouseholdDetailsError.OwnerCannotLeave

                    "not_member" in msg -> HouseholdDetailsError.NotMember

                    "same_user" in msg -> HouseholdDetailsError.SameUser

                    "member_not_settled" in msg ||
                    "not_settled" in msg -> HouseholdDetailsError.NotSettled

                    "member_not_found" in msg ||
                    "not found" in msg || "0 rows" in msg ||
                    "pgrst116" in msg -> HouseholdDetailsError.NotFound

                    "not_admin" in msg ||
                    "cannot_remove_admin" in msg ||
                    "permission" in msg || "policy" in msg ||
                    "denied" in msg || "403" in msg ||
                    "rls" in msg || e.statusCode == 403 -> HouseholdDetailsError.NotAllowed

                    else -> HouseholdDetailsError.Unknown
                }
            }

            else -> HouseholdDetailsError.Unknown
        }
    }
}
