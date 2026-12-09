package com.softwarica.splitstay.view.household

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.viewmodel.household.HouseholdDetailsUiState



@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsLoadingPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(isLoading = true)
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsMemberViewPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            currentUserId = "user2",
            isAdmin = false,
            household = HouseholdDetails(
                id = "1",
                name = "Test Hostel",
                inviteCode = "KTM-7248",
                createdBy = "user1",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "user1", name = "Nosin Shrestha", role = "owner"),
                    HouseholdMember(householdId = "1", userId = "user2", name = "Nosin Shrestha", role = "member")
                )
            )
        )
    )
}

@Preview(showBackground = true, heightDp = 980)
@Composable
private fun DetailsDeleteHouseholdPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            currentUserId = "user1",
            isAdmin = true,
            household = HouseholdDetails(
                id = "1",
                name = "Roommates KTM",
                inviteCode = "KTM-7248",
                createdBy = "user1",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "user1", name = "Aayush", role = "owner"),
                    HouseholdMember(householdId = "1", userId = "user2", name = "Bikash", role = "member")
                )
            )
        )
    )
}