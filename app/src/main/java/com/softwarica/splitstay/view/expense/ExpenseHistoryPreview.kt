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
            uiState = ExpenseHistoryUiState(isLoading = true)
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
            )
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
            )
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
                hasMore = true,
                expenses = listOf(
                    ExpenseHistoryRowUi(
                        id = "e1",
                        title = "Monthly Internet Bill",
                        formattedAmount = "NPR 1,500.00",
                        payerName = "Aayush",
                        formattedDateTime = "Dec 3, 2026 · 7:15 PM",
                        canEdit = true
                    ),
                    ExpenseHistoryRowUi(
                        id = "e2",
                        title = "Groceries & Drinking Water",
                        formattedAmount = "NPR 840.50",
                        payerName = "Bikash",
                        formattedDateTime = "Dec 2, 2026 · 5:42 PM"
                    ),
                    ExpenseHistoryRowUi(
                        id = "e3",
                        title = "Electricity & Waste",
                        formattedAmount = "NPR 2,120.00",
                        payerName = "Chhavi",
                        formattedDateTime = "Nov 30, 2026 · 10:08 AM"
                    )
                )
            )
        )
    }
}