package com.softwarica.splitstay.view.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.EditExpenseUiState

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpenseLoadingPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(isLoading = true)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpenseLoadErrorPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(
                isLoading = false,
                isPermanentError = true,
                loadError = "Only the member who paid for this expense can edit it."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpenseFormPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(
                isLoading = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                expectedVersion = 2,
                title = "Internet bill",
                amountText = "1000.00",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash"),
                    HouseholdMember(householdId = "1", userId = "u3", role = "member", name = "Chhavi"),
                    HouseholdMember(householdId = "1", userId = "u4", role = "member", name = "Deepa")
                ),
                selectedParticipantIds = setOf("u2", "u3", "u4"),
                participantShares = mapOf(
                    "u1" to "Not included",
                    "u2" to "NPR 333.34",
                    "u3" to "NPR 333.33",
                    "u4" to "NPR 333.33"
                ),
                sharesTotalSummary = "Shares add up to NPR 1000.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpenseStaleConflictPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(
                isLoading = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                expectedVersion = 1,
                title = "Internet bill",
                amountText = "1200.00",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash")
                ),
                selectedParticipantIds = setOf("u1", "u2"),
                participantShares = mapOf(
                    "u1" to "NPR 600.00",
                    "u2" to "NPR 600.00"
                ),
                sharesTotalSummary = "Shares add up to NPR 1200.00",
                isStaleConflict = true,
                submitError = "Someone else updated this expense. Reload to see the latest."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpenseRepaymentLockedPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(
                isLoading = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                expectedVersion = 1,
                title = "Internet bill",
                amountText = "1200.00",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash")
                ),
                selectedParticipantIds = setOf("u1", "u2"),
                participantShares = mapOf(
                    "u1" to "NPR 600.00",
                    "u2" to "NPR 600.00"
                ),
                sharesTotalSummary = "Shares add up to NPR 1200.00",
                isStaleConflict = false,
                submitError = "This expense has repayments in progress or already paid, so it can't be edited."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditExpensePermanentSaveErrorPreview() {
    SplitStayTheme {
        EditExpenseScreen(
            uiState = EditExpenseUiState(
                isLoading = false,
                householdName = "Roommates KTM",
                currentUserId = "u1",
                payerName = "Aayush (You)",
                expectedVersion = 1,
                title = "Internet bill",
                amountText = "1200.00",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "u1", role = "owner", name = "Aayush"),
                    HouseholdMember(householdId = "1", userId = "u2", role = "member", name = "Bikash")
                ),
                selectedParticipantIds = setOf("u1", "u2"),
                participantShares = mapOf(
                    "u1" to "NPR 600.00",
                    "u2" to "NPR 600.00"
                ),
                sharesTotalSummary = "Shares add up to NPR 1200.00",
                isStaleConflict = false,
                isPermanentError = true,
                submitError = "This expense could not be found."
            )
        )
    }
}
