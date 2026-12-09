package com.softwarica.splitstay.view.expense

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.DeleteExpenseUiState

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DeleteExpenseLoadingPreview() {
    SplitStayTheme {
        DeleteExpenseScreen(uiState = DeleteExpenseUiState(isLoading = true))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DeleteExpenseLoadErrorPreview() {
    SplitStayTheme {
        DeleteExpenseScreen(
            uiState = DeleteExpenseUiState(
                isLoading = false,
                loadError = "Only the member who paid for this expense can delete it."
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DeleteExpenseConfirmPreview() {
    SplitStayTheme {
        DeleteExpenseScreen(
            uiState = DeleteExpenseUiState(
                isLoading = false,
                title = "Internet bill",
                formattedAmount = "NPR 1,000.00",
                payerName = "Aayush (You)",
                participantCount = 3
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DeleteExpenseErrorPreview() {
    SplitStayTheme {
        DeleteExpenseScreen(
            uiState = DeleteExpenseUiState(
                isLoading = false,
                title = "Internet bill",
                formattedAmount = "NPR 1,000.00",
                payerName = "Aayush (You)",
                participantCount = 3,
                deleteError = "No connection. Check your internet and try again."
            )
        )
    }
}