package com.softwarica.splitstay.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a household row from the `household` table.
 */
@Serializable
data class HouseholdDetails(
    val id: String = "",
    val name: String = "",
    @SerialName("invite_code") val inviteCode: String = "",
    @SerialName("created_by") val createdBy: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val members: List<HouseholdMember> = emptyList()
)
