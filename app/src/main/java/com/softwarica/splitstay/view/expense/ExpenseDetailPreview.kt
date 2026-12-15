package com.softwarica.splitstay.view.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailExcludedMemberUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailParticipantUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailUiState

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailLoadingPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(isLoading = true)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailNetworkErrorPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                isPermanentError = false,
                loadError = "Couldn't load expense. Check your connection and try again."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailPermanentErrorPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                isPermanentError = true,
                loadError = "This expense could not be found."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailPayerPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                householdName = "Kupondole Flat",
                title = "Bhat-Bhateni groceries",
                formattedAmount = "NPR 100.00",
                formattedDateTime = "Today · 2:15 PM",
                payerUserId = "u1",
                payerName = "Aayush",
                isPayerCurrentUser = true,
                isPayerInSplit = true,
                canModify = true,
                includedParticipants = listOf(
                    ExpenseDetailParticipantUi(
                        userId = "u1",
                        displayName = "Aayush",
                        isCurrentUser = true,
                        isPayer = true,
                        formattedShare = "NPR 33.34"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u2",
                        displayName = "Bikash",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 33.33"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u3",
                        displayName = "Chhavi",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 33.33"
                    )
                ),
                notInSplitMembers = listOf(
                    ExpenseDetailExcludedMemberUi(
                        userId = "u4",
                        displayName = "Deepa",
                        isCurrentUser = false,
                        isPayer = false
                    )
                ),
                sharesTotalSummary = "Shares add up to NPR 100.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailNonPayerPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                householdName = "Kupondole Flat",
                title = "WorldLink internet",
                formattedAmount = "NPR 1500.00",
                formattedDateTime = "Yesterday · 6:40 PM",
                payerUserId = "u2",
                payerName = "Suman",
                isPayerCurrentUser = false,
                isPayerInSplit = true,
                canModify = false,
                includedParticipants = listOf(
                    ExpenseDetailParticipantUi(
                        userId = "u1",
                        displayName = "Aayush",
                        isCurrentUser = true,
                        isPayer = false,
                        formattedShare = "NPR 500.00"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u2",
                        displayName = "Suman",
                        isCurrentUser = false,
                        isPayer = true,
                        formattedShare = "NPR 500.00"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u3",
                        displayName = "Priya",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 500.00"
                    )
                ),
                sharesTotalSummary = "Shares add up to NPR 1500.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailPayerExcludedPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                householdName = "Kupondole Flat",
                title = "Kitchen gas refill",
                formattedAmount = "NPR 1800.00",
                formattedDateTime = "5 Dec · 11:20 AM",
                payerUserId = "u1",
                payerName = "Aayush",
                isPayerCurrentUser = true,
                isPayerInSplit = false,
                canModify = true,
                includedParticipants = listOf(
                    ExpenseDetailParticipantUi(
                        userId = "u2",
                        displayName = "Bikash",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 900.00"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u3",
                        displayName = "Chhavi",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 900.00"
                    )
                ),
                notInSplitMembers = listOf(
                    ExpenseDetailExcludedMemberUi(
                        userId = "u1",
                        displayName = "Aayush",
                        isCurrentUser = true,
                        isPayer = true
                    )
                ),
                sharesTotalSummary = "Shares add up to NPR 1800.00"
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseDetailMismatchWarningPreview() {
    SplitStayTheme {
        ExpenseDetailScreen(
            uiState = ExpenseDetailUiState(
                isLoading = false,
                householdName = "Kupondole Flat",
                title = "Water jar delivery",
                formattedAmount = "NPR 100.00",
                formattedDateTime = "Today · 8:05 AM",
                payerUserId = "u2",
                payerName = "Bikash",
                isPayerCurrentUser = false,
                isPayerInSplit = true,
                canModify = false,
                includedParticipants = listOf(
                    ExpenseDetailParticipantUi(
                        userId = "u1",
                        displayName = "Aayush",
                        isCurrentUser = true,
                        isPayer = false,
                        formattedShare = "NPR 33.33"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u2",
                        displayName = "Bikash",
                        isCurrentUser = false,
                        isPayer = true,
                        formattedShare = "NPR 33.33"
                    ),
                    ExpenseDetailParticipantUi(
                        userId = "u3",
                        displayName = "Chhavi",
                        isCurrentUser = false,
                        isPayer = false,
                        formattedShare = "NPR 33.33"
                    )
                ),
                sharesTotalSummary = null,
                shareMismatchError = "Saved shares add up to NPR 99.99, which differs from the total NPR 100.00. Reload to verify."
            )
        )
    }
}
