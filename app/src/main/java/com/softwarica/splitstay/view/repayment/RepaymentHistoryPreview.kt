
package com.softwarica.splitstay.view.repayment

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.NotificationType
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.repayment.RepaymentItem
import com.softwarica.splitstay.viewmodel.repayment.RepaymentUiState

fun sampleRepaymentState(): RepaymentUiState {
    return RepaymentUiState(
        isLoading = false,
        householdName = "Test Hostel",
        userInitials = "NS",
        hasUnreadNotifications = true,
        showNotifications = false,
        youOwe = listOf(
            RepaymentItem(
                id = "1",
                name = "Ram Sharma",
                initials = "RS",
                description = "Your share of electricity",
                amount = 50.0
            ),
            RepaymentItem(
                id = "2",
                name = "Hari Thapa",
                initials = "HT",
                description = "Your share of groceries",
                amount = 250.0
            )
        ),
        youAreOwed = listOf(
            RepaymentItem(
                id = "3",
                name = "Sita Sharma",
                initials = "SS",
                description = "Their share of groceries",
                amount = 600.0
            ),
            RepaymentItem(
                id = "4",
                name = "Ram Sharma",
                initials = "RS",
                description = "Their share of internet",
                amount = 500.0
            )
        ),
        notifications = listOf(
            AppNotification(
                id = "1",
                type = NotificationType.APPROVAL_REQUEST,
                title = "Payment verification",
                message = "A household member has marked a repayment as paid. Please verify.",
                isRead = false
            ),
            AppNotification(
                id = "2",
                type = NotificationType.PAYMENT_APPROVED,
                title = "Payment approved",
                message = "Your repayment has been approved.",
                isRead = true
            ),
            AppNotification(
                id = "3",
                type = NotificationType.PAYMENT_DECLINED,
                title = "Payment declined",
                message = "Your payment verification was declined.",
                isRead = false
            ),
            AppNotification(
                id = "4",
                type = NotificationType.REMINDER,
                title = "Repayment reminder",
                message = "You have an outstanding repayment.",
                isRead = false
            )
        )
    )
}

@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 780,
    name = "Repayments"
)
@Composable
fun RepaymentHistoryPreview() {
    SplitStayTheme {
        RepaymentHistoryScreen(
            state = sampleRepaymentState()
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 780,
    name = "Repayments - Settled"
)
@Composable
fun RepaymentHistoryEmptyPreview() {
    SplitStayTheme {
        RepaymentHistoryScreen(
            state = sampleRepaymentState().copy(
                youOwe = emptyList(),
                youAreOwed = emptyList()
            )
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 780,
    name = "Repayments - Notifications"
)
@Composable
fun RepaymentNotificationPreview() {
    SplitStayTheme {
        RepaymentHistoryScreen(
            state = sampleRepaymentState().copy(
                showNotifications = true
            )
        )
    }
}
