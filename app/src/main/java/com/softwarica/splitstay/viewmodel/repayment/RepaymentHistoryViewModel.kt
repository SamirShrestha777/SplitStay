package com.softwarica.splitstay.viewmodel.repayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.Repayment
import com.softwarica.splitstay.model.RepaymentStatus
import com.softwarica.splitstay.repository.RepaymentRepository
import com.softwarica.splitstay.repository.RepaymentRepositoryImpl
import com.softwarica.splitstay.view.repayment.RepaymentItem
import com.softwarica.splitstay.view.repayment.RepaymentUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RepaymentHistoryViewModel(
    private val householdId: String,
    private val repository: RepaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RepaymentUiState(isLoading = true)
    )

    val uiState: StateFlow<RepaymentUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        load()
    }

    fun load() {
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
                                ?.message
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
                            errorMessage = error.message
                                ?: "Couldn't load repayments.",
                            snackbarMessage = notificationsResult
                                .exceptionOrNull()
                                ?.message
                        )
                    }
                }
        }
    }

    fun onMarkPaid(item: RepaymentItem) {
        if (_uiState.value.busyItemId != null || item.awaitingApproval) return

        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            repository.markPaid(householdId, item.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = "Approval request sent to ${item.name}"
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = error.message
                                ?: "Couldn't send approval request."
                        )
                    }
                }
        }
    }

    fun onRemind(item: RepaymentItem) {
        if (_uiState.value.busyItemId != null) return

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
                            snackbarMessage = error.message
                                ?: "Couldn't send reminder."
                        )
                    }
                }
        }
    }

    fun onApprove(item: RepaymentItem) {
        if (_uiState.value.busyItemId != null) return

        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            repository.approvePayment(item.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = "Payment approved."
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = error.message
                                ?: "Couldn't approve payment."
                        )
                    }
                }
        }
    }

    fun onDecline(item: RepaymentItem) {
        if (_uiState.value.busyItemId != null) return

        _uiState.update {
            it.copy(busyItemId = item.id)
        }

        viewModelScope.launch {
            repository.declinePayment(item.id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = "Payment declined."
                        )
                    }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            busyItemId = null,
                            snackbarMessage = error.message
                                ?: "Couldn't decline payment."
                        )
                    }
                }
        }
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
                        snackbarMessage = error.message
                            ?: "Couldn't load notifications."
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
                            snackbarMessage = error.message
                                ?: "Couldn't update notifications."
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
        description = "Your share of $title",
        amount = amount,
        awaitingApproval = status == RepaymentStatus.AWAITING_APPROVAL
    )

    private fun Repayment.toOwedItem(): RepaymentItem {
        val awaiting = status == RepaymentStatus.AWAITING_APPROVAL

        return RepaymentItem(
            id = id,
            name = fromName,
            initials = initialsOf(fromName),
            description = if (awaiting) {
                "Says they paid for $title"
            } else {
                "Their share of $title"
            },
            amount = amount,
            awaitingApproval = awaiting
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
        private val repository: RepaymentRepository = RepaymentRepositoryImpl()
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RepaymentHistoryViewModel(householdId, repository) as T
    }
}
