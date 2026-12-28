package com.softwarica.splitstay.viewmodel.repayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentError
import com.softwarica.splitstay.repository.RepaymentRepository
import com.softwarica.splitstay.repository.RepaymentRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class RepaymentHistoryViewModel(
    private val householdId: String,
    private val repository: RepaymentRepository,
    private val requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RepaymentUiState(isLoading = true)
    )

    val uiState: StateFlow<RepaymentUiState> = _uiState.asStateFlow()

    private val rejectCoordinator = RejectRepaymentCoordinator(repository)

    private val confirmCoordinator = ConfirmRepaymentCoordinator(repository)

    init {
        load()
    }

    fun refresh() {
        load()
    }

    fun onTabSelected(tab: RepaymentTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == RepaymentTab.HISTORY) loadHistory()
    }

    fun loadHistory() {
        if (_uiState.value.isHistoryLoading) return
        _uiState.update {
            it.copy(isHistoryLoading = true, historyErrorMessage = null)
        }

        viewModelScope.launch {
            repository.getRepaymentHistory(householdId)
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isHistoryLoading = false,
                            history = toHistoryItems(list, householdId, repository.currentUserId)
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isHistoryLoading = false,
                            // Never keep showing records after access is lost.
                            history = if (error is RepaymentError.NotMember) emptyList() else it.history,
                            historyErrorMessage = historyErrorMessage(error)
                        )
                    }
                }
        }
    }

    fun load() {
        if (_uiState.value.selectedTab == RepaymentTab.HISTORY) loadHistory()

        _uiState.update {
            it.copy(isLoading = true, errorMessage = null)
        }

        viewModelScope.launch {
            val householdName = repository.getHouseholdName(householdId)
                .getOrDefault("")

            val userName = repository.getCurrentUserName()
                .getOrDefault("")

            val notificationsResult = repository.getNotifications()
            val notifications = notificationsResult.getOrDefault(emptyList())

            repository.getPendingRepayments(householdId)
                .onSuccess { list ->
                    val me = repository.currentUserId

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            householdName = householdName,
                            userInitials = initialsOf(userName),
                            youOwe = list
                                .filter { repayment ->
                                    repayment.fromUserId == me
                                }
                                .map { repayment ->
                                    repayment.toOweItem()
                                },
                            youAreOwed = list
                                .filter { repayment ->
                                    repayment.toUserId == me
                                }
                                .map { repayment ->
                                    repayment.toOwedItem()
                                },
                            notifications = notifications,
                            hasUnreadNotifications = notifications.any {
                                !it.isRead
                            },
                            snackbarMessage = notificationsResult
                                .exceptionOrNull()
                                ?.let { err -> friendlyRepaymentError(err) }
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            householdName = householdName,
                            userInitials = initialsOf(userName),
                            notifications = notifications,
                            hasUnreadNotifications = notifications.any {
                                !it.isRead
                            },
                            errorMessage = friendlyRepaymentError(error),
                            snackbarMessage = notificationsResult
                                .exceptionOrNull()
                                ?.let { err -> friendlyRepaymentError(err) }
                        )
                    }
                }
        }
    }

    fun onMarkPaid(item: RepaymentItem) {
        if (_uiState.value.busyItemId != null || _uiState.value.isSubmitting || item.awaitingApproval || item.isRejected) {
            return
        }

        val existingRetry = _uiState.value.pendingRetry
        val requestId = if (existingRetry != null && existingRetry.item.id == item.id) {
            existingRetry.requestId
        } else {
            requestIdGenerator()
        }

        executeMarkPaid(item, requestId)
    }

    fun onRetryPendingAction() {
        val pending = _uiState.value.pendingRetry ?: return
        if (_uiState.value.busyItemId != null || _uiState.value.isSubmitting) return
        executeMarkPaid(pending.item, pending.requestId)
    }

    fun onDismissPendingRetry() {
        _uiState.update { it.copy(pendingRetry = null) }
    }

    private fun executeMarkPaid(item: RepaymentItem, requestId: String) {
        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            repository.markPaid(householdId, item.id, requestId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            pendingRetry = null,
                            snackbarMessage = "Approval request sent to ${item.name}"
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    val friendly = friendlyRepaymentError(error)
                    _uiState.update { state ->
                        if (error is RepaymentError.Network) {
                            state.copy(
                                busyItemId = null,
                                pendingRetry = PendingRepaymentRetry(
                                    item = item,
                                    requestId = requestId,
                                    message = friendly
                                )
                            )
                        } else {
                            state.copy(
                                busyItemId = null,
                                pendingRetry = null,
                                snackbarMessage = friendly
                            )
                        }
                    }
                }
        }
    }

    fun onRecordClick() {
        val current = _uiState.value
        if (current.recordForm != null || current.isSubmitting || current.busyItemId != null) return
        _uiState.update { it.copy(recordForm = RecordRepaymentState()) }
        loadRecipients()
    }

    fun loadRecipients() {
        updateRecordForm { it.copy(isLoadingMembers = true, loadError = null) }
        viewModelScope.launch {
            repository.getRepaymentRecipients(householdId)
                .onSuccess { members ->
                    updateRecordForm { it.copy(isLoadingMembers = false, recipients = members) }
                }
                .onFailure { error ->
                    updateRecordForm {
                        it.copy(
                            isLoadingMembers = false,
                            loadError = if (error is RepaymentError.NotMember) {
                                friendlyRepaymentError(error)
                            } else {
                                "Couldn't load household members. Please try again."
                            }
                        )
                    }
                }
        }
    }

    fun onRecipientChange(userId: String) =
        editRecordForm { it.copy(toUserId = userId, recipientError = null) }

    fun onRecordAmountChange(text: String) =
        editRecordForm { it.copy(amountText = text, amountError = null) }

    fun onRecordTitleChange(text: String) =
        editRecordForm { it.copy(title = text, titleError = null) }

    fun onRecordDismiss() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(recordForm = null) }
    }

    fun onRecordSubmit() {
        val current = _uiState.value
        val form = current.recordForm ?: return
        if (current.isSubmitting || current.busyItemId != null) return

        val (checked, amount) = validateRecordRepayment(form)
        _uiState.update { it.copy(recordForm = checked) }
        if (amount == null) return

        submitNewRepayment(checked.toUserId.orEmpty(), amount, checked.title.trim())
    }

    private fun editRecordForm(change: (RecordRepaymentState) -> RecordRepaymentState) {
        if (_uiState.value.isSubmitting) return
        updateRecordForm { change(it).copy(submitError = null) }
    }

    private fun updateRecordForm(change: (RecordRepaymentState) -> RecordRepaymentState) {
        _uiState.update { state -> state.copy(recordForm = state.recordForm?.let(change)) }
    }

    fun submitNewRepayment(
        toUserId: String,
        amount: Double,
        title: String
    ) {
        val current = _uiState.value
        if (current.isSubmitting || current.busyItemId != null) return

        val pending = current.pendingCreate
        val requestId = if (
            pending != null &&
            pending.toUserId == toUserId &&
            pending.amount == amount &&
            pending.title == title
        ) {
            pending.requestId
        } else {
            requestIdGenerator()
        }

        executeCreateRepayment(toUserId, amount, title, requestId)
    }

    fun retryNewRepayment() {
        val pending = _uiState.value.pendingCreate ?: return
        if (_uiState.value.isSubmitting || _uiState.value.busyItemId != null) return
        executeCreateRepayment(pending.toUserId, pending.amount, pending.title, pending.requestId)
    }

    private fun executeCreateRepayment(
        toUserId: String,
        amount: Double,
        title: String,
        requestId: String
    ) {
        _uiState.update {
            it.copy(
                isSubmitting = true,
                pendingCreate = PendingCreateRepayment(
                    toUserId = toUserId,
                    amount = amount,
                    title = title,
                    requestId = requestId,
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            repository.submitRepayment(
                householdId = householdId,
                toUserId = toUserId,
                amount = amount,
                title = title,
                requestId = requestId
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            pendingCreate = null,
                            recordForm = null,
                            snackbarMessage = "Repayment recorded."
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    val friendly = friendlyRepaymentError(error)
                    // Keep what was typed so it can be corrected or retried.
                    updateRecordForm { it.copy(submitError = friendly) }
                    _uiState.update { state ->
                        if (error is RepaymentError.Network) {
                            state.copy(
                                isSubmitting = false,
                                pendingCreate = PendingCreateRepayment(
                                    toUserId = toUserId,
                                    amount = amount,
                                    title = title,
                                    requestId = requestId,
                                    errorMessage = friendly
                                )
                            )
                        } else {
                            state.copy(
                                isSubmitting = false,
                                pendingCreate = null,
                                snackbarMessage = friendly
                            )
                        }
                    }
                }
        }
    }

    fun onRemind(item: RepaymentItem) {
        if (item.isRejected) return
        if (_uiState.value.busyItemId != null || _uiState.value.isSubmitting) return

        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            repository.remind(householdId, item.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = "Reminder sent to ${item.name}"
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = friendlyRepaymentError(error)
                        )
                    }
                }
        }
    }

    fun onApprove(item: RepaymentItem) {
        if (!confirmCoordinator.canConfirm(item, _uiState.value)) return

        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            when (val outcome = confirmCoordinator.submit(item)) {
                ConfirmOutcome.Success -> _uiState.update {
                    it.copy(
                        busyItemId = null,
                        // Drop it at once so it cannot be confirmed again while reloading.
                        youAreOwed = it.youAreOwed.filterNot { owed -> owed.id == item.id },
                        snackbarMessage = "Payment confirmed."
                    )
                }
                is ConfirmOutcome.Failure -> _uiState.update {
                    it.copy(busyItemId = null, snackbarMessage = outcome.message)
                }
            }
            load()
        }
    }

    fun onRejectClick(item: RepaymentItem) {
        val current = _uiState.value
        if (current.busyItemId != null || current.isSubmitting) return
        // Only incoming requests that are waiting for a decision.
        if (!item.awaitingApproval || current.youAreOwed.none { it.id == item.id }) return

        _uiState.update { it.copy(rejectDialog = RejectDialogState(item)) }
    }

    fun onRejectReasonChange(reason: String) {
        _uiState.update { state ->
            val dialog = state.rejectDialog
            if (dialog == null || dialog.isSubmitting) {
                state
            } else {
                state.copy(
                    rejectDialog = dialog.copy(
                        reason = reason,
                        reasonError = null,
                        submitError = null
                    )
                )
            }
        }
    }

    fun onRejectDismiss() {
        _uiState.update {
            if (it.rejectDialog?.isSubmitting == true) it else it.copy(rejectDialog = null)
        }
    }

    fun onRejectConfirm() {
        val dialog = _uiState.value.rejectDialog ?: return
        val next = rejectCoordinator.prepare(dialog) ?: return

        _uiState.update {
            it.copy(
                rejectDialog = next,
                busyItemId = if (next.isSubmitting) next.item.id else it.busyItemId
            )
        }
        if (!next.isSubmitting) return

        viewModelScope.launch {
            when (val outcome = rejectCoordinator.submit(next)) {
                RejectOutcome.Success -> finishReject("Repayment rejected.")
                is RejectOutcome.Close -> finishReject(outcome.message)
                is RejectOutcome.Retry -> _uiState.update {
                    it.copy(
                        busyItemId = null,
                        rejectDialog = next.copy(
                            isSubmitting = false,
                            submitError = outcome.message
                        )
                    )
                }
            }
        }
    }

    private fun finishReject(message: String) {
        _uiState.update {
            it.copy(busyItemId = null, rejectDialog = null, snackbarMessage = message)
        }
        load()
    }

    fun onNotificationsClick() {
        if (_uiState.value.showNotifications) {
            onNotificationsDismiss()
            return
        }

        viewModelScope.launch {
            val result = repository.getNotifications()

            result.onSuccess { notifications ->
                _uiState.update {
                    it.copy(
                        notifications = notifications,
                        hasUnreadNotifications = notifications.any {
                            !it.isRead
                        },
                        showNotifications = true
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        showNotifications = true,
                        snackbarMessage = friendlyRepaymentError(error)
                    )
                }
            }
        }
    }

    fun onNotificationsDismiss() {
        _uiState.update {
            it.copy(showNotifications = false)
        }

        viewModelScope.launch {
            repository.markNotificationsRead()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            notifications = it.notifications.map { notification ->
                                notification.copy(isRead = true)
                            },
                            hasUnreadNotifications = false
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            snackbarMessage = friendlyRepaymentError(error)
                        )
                    }
                }
        }
    }

    fun onSnackbarShown() {
        _uiState.update {
            it.copy(snackbarMessage = null)
        }
    }

    private fun Repayment.toOweItem() = RepaymentItem(
        id = id,
        name = toName,
        initials = initialsOf(toName),
        description = if (status == RepaymentStatus.REJECTED) {
            "$title: rejected by $toName. Reason: ${rejectionReason.orEmpty()}"
        } else {
            "Your share of $title"
        },
        amount = amount,
        awaitingApproval = status == RepaymentStatus.AWAITING_APPROVAL,
        isRejected = status == RepaymentStatus.REJECTED,
        rejectionReason = rejectionReason
    )

    private fun Repayment.toOwedItem(): RepaymentItem {
        val awaiting = status == RepaymentStatus.AWAITING_APPROVAL

        return RepaymentItem(
            id = id,
            name = fromName,
            initials = initialsOf(fromName),
            description = when {
                status == RepaymentStatus.REJECTED ->
                    "$title: you rejected this. Reason: ${rejectionReason.orEmpty()}"
                awaiting -> "Says they paid for $title"
                else -> "Their share of $title"
            },
            amount = amount,
            awaitingApproval = awaiting,
            isRejected = status == RepaymentStatus.REJECTED,
            rejectionReason = rejectionReason
        )
    }

    private fun initialsOf(name: String): String =
        name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") {
                it.first().uppercase()
            }

    class Factory(
        private val householdId: String,
        private val repository: RepaymentRepository = RepaymentRepositoryImpl(),
        private val requestIdGenerator: () -> String = { UUID.randomUUID().toString() }
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RepaymentHistoryViewModel(householdId, repository, requestIdGenerator) as T
    }
}
