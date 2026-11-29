package com.softwarica.splitstay.repository

import com.softwarica.splitstay.model.CreateHouseholdModel

interface CreateHouseholdRepo {

    fun createHousehold(
        name: String,
        inviteCode: String,
        callback: (Boolean, String, CreateHouseholdModel?) -> Unit
    )

    fun getHouseholdById(
        id: String,
        callback: (Boolean, String, CreateHouseholdModel?) -> Unit
    )

    fun updateHouseholdName(
        id: String,
        name: String,
        callback: (Boolean, String) -> Unit
    )

    fun deleteHousehold(
        id: String,
        callback: (Boolean, String) -> Unit
    )
}