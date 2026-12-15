package com.softwarica.splitstay.repository

import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A household the signed-in user already belongs to. */
data class JoinedHousehold(
    val id: String,
    val name: String,
    val role: String
) {
    val isOwner: Boolean get() = role.equals("owner", ignoreCase = true)
}

interface JoinHouseholdRepo {

    /**
     * Joins the signed-in user to the household that owns [inviteCode].
     * callback(success, message, householdId)
     */
    fun joinHousehold(
        inviteCode: String,
        callback: (Boolean, String, String?) -> Unit
    )

    /**
     * Lists every household the signed-in user already belongs to (most recently joined first).
     * callback(success, message, households)
     */
    fun getMyHouseholds(
        callback: (Boolean, String, List<JoinedHousehold>) -> Unit
    )
}

@Serializable
private data class JoinMembershipRow(
    @SerialName("household_id") val householdId: String = "",
    val role: String = "member",
    @SerialName("joined_at") val joinedAt: String = ""
)

@Serializable
private data class JoinHouseholdNameRow(
    val id: String = "",
    val name: String = ""
)

class JoinHouseholdRepoImpl : JoinHouseholdRepo {

    private val supabase = SupabaseClientProvider.client
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun joinHousehold(
        inviteCode: String,
        callback: (Boolean, String, String?) -> Unit
    ) {
        scope.launch {
            try {
                val householdId = supabase.postgrest.rpc(
                    function = "join_household",
                    parameters = buildJsonObject {
                        put("code", inviteCode.trim().uppercase())
                    }
                ).decodeAs<String>()

                if (householdId.isBlank()) {
                    withContext(Dispatchers.Main) {
                        callback(false, "Something went wrong. Please try again.", null)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        callback(true, "Joined household", householdId)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e), null) }
            }
        }
    }

    override fun getMyHouseholds(
        callback: (Boolean, String, List<JoinedHousehold>) -> Unit
    ) {
        scope.launch {
            try {
                val households = loadMyHouseholds()
                withContext(Dispatchers.Main) { callback(true, "Households loaded", households) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e), emptyList()) }
            }
        }
    }

    private suspend fun loadMyHouseholds(): List<JoinedHousehold> {
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("not signed in")

        val memberships = supabase.postgrest["household_member"]
            .select(columns = Columns.raw("household_id, role, joined_at")) {
                filter { eq("user_id", userId) }
                order(column = "joined_at", order = Order.DESCENDING)
            }
            .decodeList<JoinMembershipRow>()

        if (memberships.isEmpty()) return emptyList()

        val ids = memberships.map { it.householdId }.filter { it.isNotBlank() }.distinct()
        val namesById = supabase.postgrest["household"]
            .select(columns = Columns.raw("id, name")) {
                filter { isIn("id", ids) }
            }
            .decodeList<JoinHouseholdNameRow>()
            .associate { it.id to it.name }

        return memberships.mapNotNull { m ->
            val name = namesById[m.householdId] ?: return@mapNotNull null
            JoinedHousehold(id = m.householdId, name = name, role = m.role)
        }
    }

    private fun friendlyError(e: Exception): String {
        Log.e("JoinHouseholdRepo", "Supabase error", e)
        val msg = e.message.orEmpty().lowercase()
        return when {
            "invalid_code" in msg ->
                "That invite code doesn't match any household."
            "not_signed_in" in msg || "not signed in" in msg || "jwt" in msg ->
                "You're not signed in. Please log in again."
            "unable to resolve host" in msg || "timeout" in msg ||
                    "failed to connect" in msg || "network" in msg ->
                "Can't reach the server. Check your internet connection."
            "permission" in msg || "42501" in msg || "row-level security" in msg ->
                "You don't have permission to do that."
            else -> "Something went wrong. Please try again."
        }
    }
}