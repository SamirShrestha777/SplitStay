package com.softwarica.splitstay.view.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryRowUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryUiState

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseHistoryLoadingPreview() {
    SplitStayTheme {
        ExpenseHistoryScreen(
            uiState = ExpenseHistoryUiState(isLoading = true),
            householdName = "Kupondole Flat",
            userInitials = "AS"
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseHistoryEmptyPreview() {
    SplitStayTheme {
        ExpenseHistoryScreen(
            uiState = ExpenseHistoryUiState(
                isLoading = false,
                expenses = emptyList()
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS"
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseHistoryErrorPreview() {
    SplitStayTheme {
        ExpenseHistoryScreen(
            uiState = ExpenseHistoryUiState(
                isLoading = false,
                errorMessage = "Couldn't load expenses. Check your connection and try again."
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS"
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ExpenseHistoryDataPreview() {
    SplitStayTheme {
        ExpenseHistoryScreen(
            uiState = ExpenseHistoryUiState(
                isLoading = false,
                hasMore = false,
                expenses = listOf(
                    ExpenseHistoryRowUi(
                        id = "e1",
                        title = "March rent",
                        formattedAmount = "NPR 18,000",
                        payerName = "Priya",
                        formattedDateTime = "Today"
                    ),
                    ExpenseHistoryRowUi(
                        id = "e2",
                        title = "WorldLink internet",
                        formattedAmount = "NPR 1,500",
                        payerName = "Suman",
                        formattedDateTime = "Yesterday"
                    ),
                    ExpenseHistoryRowUi(
                        id = "e3",
                        title = "Bhat-Bhateni groceries",
                        formattedAmount = "NPR 3,240",
                        payerName = "You",
                        formattedDateTime = "2 Mar",
                        canEdit = true
                    ),
                    ExpenseHistoryRowUi(
                        id = "e4",
                        title = "NEA electricity",
                        formattedAmount = "NPR 2,180",
                        payerName = "Anish",
                        formattedDateTime = "28 Feb"
                    )
                )
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS",
            hasUnreadNotifications = true,
            rowStatus = { row ->
                when (row.id) {
                    "e1" -> ExpenseRowStatus("You owe NPR 4,500", ExpenseRowStatus.Kind.OWE)
                    "e2" -> ExpenseRowStatus("You owe NPR 375", ExpenseRowStatus.Kind.OWE)
                    "e3" -> ExpenseRowStatus("You are owed NPR 2,430", ExpenseRowStatus.Kind.OWED)
                    "e4" -> ExpenseRowStatus("Settled", ExpenseRowStatus.Kind.SETTLED)
                    else -> null
                }
            }
        )
    }
}