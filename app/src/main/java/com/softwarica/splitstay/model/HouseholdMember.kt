package com.softwarica.splitstay.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a member row from the `household_member` table merged with profile display name.
 */
@Serializable
data class HouseholdMember(
    @SerialName("household_id") val householdId: String = "",
    @SerialName("user_id") val userId: String = "",
    val role: String = "member",
    @SerialName("joined_at") val joinedAt: String = "",
    val name: String = ""
)
