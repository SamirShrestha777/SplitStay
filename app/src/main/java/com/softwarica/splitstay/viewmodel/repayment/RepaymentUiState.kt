package com.softwarica.splitstay.viewmodel.repayment

import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentError

data class RepaymentItem(
    val id: String,
    val name: String,
    val initials: String,
    val description: String,
    val amount: Double,
    val awaitingApproval: Boolean = false,
    val isRejected: Boolean = false,
    val rejectionReason: String? = null
)

data class PendingRepaymentRetry(
    val item: RepaymentItem,
    val requestId: String,
    val message: String
)

data class PendingCreateRepayment(
    val toUserId: String,
    val amount: Double,
    val title: String,
    val requestId: String,
    val errorMessage: String? = null
)

enum class RepaymentTab { OPEN, HISTORY }

data class RepaymentHistoryItem(
    val id: String,
    val title: String,
    val senderName: String,
    val recipientName: String,
    val amount: Double,
    val dateLabel: String,
    val status: RepaymentStatus,
    val sentByMe: Boolean,
    val rejectionReason: String? = null
)

data class RepaymentUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val busyItemId: String? = null,
    val pendingRetry: PendingRepaymentRetry? = null,
    val pendingCreate: PendingCreateRepayment? = null,
    val recordForm: RecordRepaymentState? = null,
    val householdName: String = "",
    val userInitials: String = "",
    val hasUnreadNotifications: Boolean = false,
    val youOwe: List<RepaymentItem> = emptyList(),
    val youAreOwed: List<RepaymentItem> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val showNotifications: Boolean = false,
    val rejectDialog: RejectDialogState? = null,
    val selectedTab: RepaymentTab = RepaymentTab.OPEN,
    val history: List<RepaymentHistoryItem> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val historyErrorMessage: String? = null
)

fun friendlyRepaymentError(error: Throwable?): String = when (error) {
    is RepaymentError.Network ->
        "Not saved yet — connection interrupted. Tap Retry to try again safely."
    is RepaymentError.NotMember ->
        "You don't have permission to update repayments in this household."
    is RepaymentError.NotFound ->
        "This repayment record could not be found."
    is RepaymentError.InvalidAmount ->
        "Repayment amount must be greater than zero."
    is RepaymentError.InvalidRecipient ->
        "Please choose a valid household member to pay."
    is RepaymentError.AlreadyProcessed ->
        "This repayment has already been updated and can no longer be edited."
    is RepaymentError.DuplicateRequest ->
        "This repayment request was already processed."
    is RepaymentError.StaleEdit ->
        "This repayment was updated elsewhere. Reload the latest details before saving."
    is RepaymentError.NotSender ->
        "Only the member who owes this repayment can edit it."
    is RepaymentError.NotRecipient ->
        "Only the member receiving this repayment can reject it."
    is RepaymentError.InvalidReason ->
        "Enter a reason of up to $MAX_REJECTION_REASON_LENGTH characters."
    is RepaymentError.InvalidTitle ->
        "Title must be between 1 and 100 characters."
    else ->
        "Something went wrong. Please try again."
}
