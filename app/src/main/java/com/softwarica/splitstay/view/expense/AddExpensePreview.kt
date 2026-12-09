package com.softwarica.splitstay.view.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.AddExpenseUiState

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddExpenseLoadingPreview() {
    SplitStayTheme {
        AddExpenseScreen(
            uiState = AddExpenseUiState(isLoadingMembers = true)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddExpenseFormPreview() {
    SplitStayTheme {
        AddExpenseScreen(
            uiState = AddExpenseUiState(
                isLoadingMembers = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                title = "Internet bill",
                amountText = "1000",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash"),
                    HouseholdMember(householdId = "1", userId = "u3", role = "member", name = "Chhavi")
                ),
                selectedParticipantIds = setOf("u1", "u2", "u3"),
                participantShares = mapOf(
                    "u1" to "NPR 333.34",
                    "u2" to "NPR 333.33",
                    "u3" to "NPR 333.33"
                ),
                sharesTotalSummary = "Shares add up to NPR 1000.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddExpenseUnevenSplitPreview() {
    SplitStayTheme {
        AddExpenseScreen(
            uiState = AddExpenseUiState(
                isLoadingMembers = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                title = "Snacks",
                amountText = "100.01",
                members = listOf(
                    HouseholdMember(
                        householdId = "1",
                        userId = "u1",
                        role = "owner",
                        joinedAt = "2026-12-03T10:00:00Z",
                        name = "Aayush"
                    ),
                    HouseholdMember(
                        householdId = "1",
                        userId = "u2",
                        role = "member",
                        joinedAt = "2026-12-01T10:00:00Z",
                        name = "Bikash"
                    ),
                    HouseholdMember(
                        householdId = "1",
                        userId = "u3",
                        role = "member",
                        joinedAt = "2026-12-02T10:00:00Z",
                        name = "Chhavi"
                    )
                ),
                selectedParticipantIds = setOf("u1", "u2", "u3"),
                participantShares = mapOf(
                    "u1" to "NPR 33.33",
                    "u2" to "NPR 33.34",
                    "u3" to "NPR 33.34"
                ),
                sharesTotalSummary = "Shares add up to NPR 100.01"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddExpensePartialSelectionPayerExcludedPreview() {
    SplitStayTheme {
        AddExpenseScreen(
            uiState = AddExpenseUiState(
                isLoadingMembers = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                title = "Roommate dinner",
                amountText = "1000",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash"),
                    HouseholdMember(householdId = "1", userId = "u3", role = "member", name = "Chhavi"),
                    HouseholdMember(householdId = "1", userId = "u4", role = "member", name = "Deepa")
                ),
                selectedParticipantIds = setOf("u2", "u3"),
                participantShares = mapOf(
                    "u1" to "Not included",
                    "u2" to "NPR 500.00",
                    "u3" to "NPR 500.00",
                    "u4" to "Not included"
                ),
                sharesTotalSummary = "Shares add up to NPR 1000.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddExpenseValidationErrorPreview() {
    SplitStayTheme {
        AddExpenseScreen(
            uiState = AddExpenseUiState(
                isLoadingMembers = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                title = "",
                amountText = "0",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash")
                ),
                selectedParticipantIds = emptySet(),
                participantShares = mapOf(
                    "u1" to "Not included",
                    "u2" to "Not included"
                ),
                titleError = "Title is required",
                amountError = "Amount must be greater than 0",
                participantsError = "Select at least 1 participant"
            )
        )
    }
}
