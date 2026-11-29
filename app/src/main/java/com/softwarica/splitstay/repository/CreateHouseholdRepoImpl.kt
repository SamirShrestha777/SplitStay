package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.CreateHouseholdModel
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import android.util.Log

@Serializable
private data class HouseholdInsert(
    val name: String,
    @SerialName("invite_code") val inviteCode: String
)

class CreateHouseholdRepoImpl : CreateHouseholdRepo {

    private val supabase = SupabaseClientProvider.client
    private val table = "household"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun createHousehold(
        name: String,
        inviteCode: String,
        callback: (Boolean, String, CreateHouseholdModel?) -> Unit
    ) {
        scope.launch {
            try {
                val created = supabase.from(table)
                    .insert(HouseholdInsert(name.trim(), inviteCode)) { select() }
                    .decodeSingle<CreateHouseholdModel>()
                withContext(Dispatchers.Main) { callback(true, "Household created", created) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e), null) }
            }
        }
    }

    override fun getHouseholdById(
        id: String,
        callback: (Boolean, String, CreateHouseholdModel?) -> Unit
    ) {
        scope.launch {
            try {
                val household = supabase.from(table)
                    .select { filter { eq("id", id) } }
                    .decodeSingleOrNull<CreateHouseholdModel>()
                withContext(Dispatchers.Main) {
                    if (household != null) callback(true, "Household fetched", household)
                    else callback(false, "Household not found", null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e), null) }
            }
        }
    }

    override fun updateHouseholdName(
        id: String,
        name: String,
        callback: (Boolean, String) -> Unit
    ) {
        scope.launch {
            try {
                supabase.from(table).update({ set("name", name.trim()) }) {
                    filter { eq("id", id) }
                }
                withContext(Dispatchers.Main) { callback(true, "Household updated") }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e)) }
            }
        }
    }

    override fun deleteHousehold(id: String, callback: (Boolean, String) -> Unit) {
        scope.launch {
            try {
                supabase.from(table).delete { filter { eq("id", id) } }
                withContext(Dispatchers.Main) { callback(true, "Household deleted") }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { callback(false, friendlyError(e)) }
            }
        }
    }

    private fun friendlyError(e: Exception): String {
        Log.e("CreateHouseholdRepo", "Supabase error", e)
        val msg = e.message.orEmpty().lowercase()
        return when {
            "23505" in msg || "duplicate key" in msg ->
                "That invite code is already taken. Please try again."
            "unable to resolve host" in msg || "timeout" in msg ||
                    "failed to connect" in msg || "network" in msg ->
                "Can't reach the server. Check your internet connection."
            "row-level security" in msg || "42501" in msg || "permission" in msg ->
                "You don't have permission to do that."
            "null value" in msg || "23502" in msg ->
                "Something is missing on the server (owner not set)."
            "not signed in" in msg ->
                "You're not signed in. Please log in again."
            else -> "Something went wrong. Please try again."
        }
    }
}