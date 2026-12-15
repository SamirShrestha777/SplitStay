package com.softwarica.splitstay.viewmodel.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.repository.HouseholdDetailsError
import com.softwarica.splitstay.repository.HouseholdDetailsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Household Details screen.
 */
class HouseholdDetailsViewModel(
    private val householdId: String,
    private val repository: HouseholdDetailsRepository = HouseholdDetailsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HouseholdDetailsUiState())
    val uiState: StateFlow<HouseholdDetailsUiState> = _uiState.asStateFlow()

    init {
        loadDetails()
    }

    fun refresh() {
        loadDetails()
    }

    private fun loadDetails(showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }

            repository.getHouseholdDetails(householdId).fold(
                onSuccess = { details ->
                    val currentUserId = repository.currentUserId()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            household = details,
                            currentUserId = currentUserId,
                            isAdmin = currentUserId != null && details.createdBy == currentUserId,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    if (showLoading) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = friendlyMessage(error)
                            )
                        }
                    }
                }
            )
        }
    }

    // ── Delete household actions ───────────────────────────────────────────────

    fun onDeleteClick() {
        if (!_uiState.value.isAdmin) return
        _uiState.update {
            it.copy(showDeleteDialog = true, confirmText = "", deleteError = null)
        }
    }

    fun onConfirmTextChange(text: String) {
        _uiState.update { it.copy(confirmText = text, deleteError = null) }
    }

    fun onDismissDialog() {
        if (_uiState.value.isDeleting) return
        _uiState.update {
            it.copy(showDeleteDialog = false, confirmText = "", deleteError = null)
        }
    }

    fun onConfirmDelete() {
        val state = _uiState.value
        // Double-tap protection and guards
        if (state.isDeleting) return
        if (!state.isAdmin) return
        val household = state.household ?: return
        if (state.confirmText.trim() != household.name) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, deleteError = null) }

            repository.deleteHousehold(householdId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            showDeleteDialog = false,
                            isDeleted = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deleteError = friendlyDeleteMessage(error)
                        )
                    }
                }
            )
        }
    }

    private fun friendlyDeleteMessage(error: Throwable): String {
        return when (error) {
            is HouseholdDetailsError.NotAllowed -> "Only the admin can delete this household."
            is HouseholdDetailsError.NotFound -> "Household not found. It may have been deleted already."
            is HouseholdDetailsError.Network -> "Couldn't delete. Check your connection and try again."
            else -> "Couldn't delete. Check your connection and try again."
        }
    }

    // ── Remove member actions ─────────────────────────────────────────────────

    fun onRemoveClick(member: HouseholdMember) {
        val state = _uiState.value
        if (state.isRemoving) return
        if (!state.isAdmin) return
        if (isAdminMember(member, state.household)) return

        _uiState.update {
            it.copy(
                memberToRemove = member,
                removeError = null,
                removedMessage = null
            )
        }
    }

    fun onDismissRemoveDialog() {
        if (_uiState.value.isRemoving) return
        _uiState.update { it.copy(memberToRemove = null, removeError = null) }
    }

    fun onConfirmRemove() {
        val state = _uiState.value
        // Double-tap protection and guards
        if (state.isRemoving) return
        if (!state.isAdmin) return
        val member = state.memberToRemove ?: return
        if (isAdminMember(member, state.household)) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRemoving = true, removeError = null) }

            repository.removeMember(householdId, member.userId).fold(
                onSuccess = {
                    val memberName = member.name.ifBlank { "Member" }
                    _uiState.update { current ->
                        current.copy(
                            isRemoving = false,
                            memberToRemove = null,
                            removeError = null,
                            removedMessage = "$memberName removed",
                            household = current.household?.let { h ->
                                h.copy(members = h.members.filterNot { it.userId == member.userId })
                            }
                        )
                    }
                    loadDetails(showLoading = false)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isRemoving = false,
                            removeError = friendlyRemoveMessage(error, member.name)
                        )
                    }
                }
            )
        }
    }

    fun onRemovedMessageShown() {
        _uiState.update { it.copy(removedMessage = null) }
    }

    // ── Transfer admin actions ────────────────────────────────────────────────

    fun onMakeAdminClick(member: HouseholdMember) {
        val state = _uiState.value
        if (state.isTransferringAdmin || state.isRemoving || state.isDeleting) return
        if (!state.isAdmin) return
        if (isAdminMember(member, state.household)) return

        _uiState.update {
            it.copy(
                memberToMakeAdmin = member,
                transferAdminError = null,
                transferAdminMessage = null
            )
        }
    }

    fun onDismissTransferAdminDialog() {
        if (_uiState.value.isTransferringAdmin) return
        _uiState.update { it.copy(memberToMakeAdmin = null, transferAdminError = null) }
    }

    fun onConfirmTransferAdmin() {
        val state = _uiState.value
        if (state.isTransferringAdmin) return
        if (!state.isAdmin) return
        val member = state.memberToMakeAdmin ?: return
        if (isAdminMember(member, state.household)) return

        viewModelScope.launch {
            _uiState.update { it.copy(isTransferringAdmin = true, transferAdminError = null) }

            repository.transferAdmin(householdId, member.userId).fold(
                onSuccess = {
                    val currentUserId = repository.currentUserId()
                    _uiState.update { current ->
                        current.copy(
                            isTransferringAdmin = false,
                            memberToMakeAdmin = null,
                            transferAdminError = null,
                            transferAdminMessage = "Admin transferred",
                            isAdmin = false,
                            household = current.household?.let { h ->
                                h.copy(
                                    createdBy = member.userId,
                                    members = h.members.map { m ->
                                        when (m.userId) {
                                            member.userId -> m.copy(role = "owner")
                                            currentUserId -> m.copy(role = "member")
                                            else -> m
                                        }
                                    }.sortedWith(
                                        compareBy<HouseholdMember>(
                                            { !(it.userId == member.userId || it.role.equals("owner", ignoreCase = true)) },
                                            { it.joinedAt }
                                        )
                                    )
                                )
                            }
                        )
                    }
                    loadDetails(showLoading = false)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isTransferringAdmin = false,
                            transferAdminError = friendlyTransferAdminMessage(error)
                        )
                    }
                }
            )
        }
    }

    fun onTransferAdminMessageShown() {
        _uiState.update { it.copy(transferAdminMessage = null) }
    }

    fun onExpenseAdded() {
        _uiState.update { it.copy(expenseAddedMessage = "Expense added") }
    }

    fun onExpenseAddedMessageShown() {
        _uiState.update { it.copy(expenseAddedMessage = null) }
    }

    // ── Renew invite code actions ─────────────────────────────────────────────

    fun onRenewCodeClick() {
        val state = _uiState.value
        if (state.isRenewingCode || state.isLeaving || state.isTransferringAdmin ||
            state.isRemoving || state.isDeleting
        ) {
            return
        }
        if (!state.isAdmin) return
        if (state.household == null) return

        _uiState.update {
            it.copy(
                showRenewCodeDialog = true,
                renewCodeError = null,
                renewCodeMessage = null
            )
        }
    }

    fun onDismissRenewCodeDialog() {
        if (_uiState.value.isRenewingCode) return
        _uiState.update { it.copy(showRenewCodeDialog = false, renewCodeError = null) }
    }

    fun onConfirmRenewCode() {
        val state = _uiState.value
        if (state.isRenewingCode) return
        if (!state.isAdmin) return
        if (state.household == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRenewingCode = true, renewCodeError = null) }

            repository.renewInviteCode(householdId).fold(
                onSuccess = { newCode ->
                    _uiState.update { current ->
                        current.copy(
                            isRenewingCode = false,
                            showRenewCodeDialog = false,
                            renewCodeError = null,
                            renewCodeMessage = "Invite code renewed",
                            household = current.household?.copy(inviteCode = newCode)
                        )
                    }
                    loadDetails(showLoading = false)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isRenewingCode = false,
                            renewCodeError = friendlyRenewCodeMessage(error)
                        )
                    }
                }
            )
        }
    }

    fun onRenewCodeMessageShown() {
        _uiState.update { it.copy(renewCodeMessage = null) }
    }

    private fun friendlyRenewCodeMessage(error: Throwable): String {
        return when (error) {
            is HouseholdDetailsError.NotAllowed ->
                "Only the admin can renew the code."
            is HouseholdDetailsError.Network ->
                "Couldn't renew code. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    // ── Leave household actions ───────────────────────────────────────────────

    fun onLeaveClick() {
        val state = _uiState.value
        if (state.isLeaving || state.isTransferringAdmin || state.isRemoving || state.isDeleting) return
        if (state.isAdmin) return
        if (state.household == null) return

        _uiState.update { it.copy(showLeaveDialog = true, leaveError = null) }
    }

    fun onDismissLeaveDialog() {
        if (_uiState.value.isLeaving) return
        _uiState.update { it.copy(showLeaveDialog = false, leaveError = null) }
    }

    fun onConfirmLeave() {
        val state = _uiState.value
        if (state.isLeaving) return
        if (state.isAdmin) return
        if (state.household == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLeaving = true, leaveError = null) }

            repository.leaveHousehold(householdId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLeaving = false,
                            showLeaveDialog = false,
                            leaveError = null,
                            household = null,
                            hasLeft = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLeaving = false,
                            leaveError = friendlyLeaveMessage(error)
                        )
                    }
                }
            )
        }
    }

    private fun friendlyLeaveMessage(error: Throwable): String {
        return when (error) {
            is HouseholdDetailsError.OwnerCannotLeave ->
                "Transfer admin first."
            is HouseholdDetailsError.NotSettled ->
                "You still have unsettled dues."
            is HouseholdDetailsError.NotMember ->
                "You are not a member of this household."
            is HouseholdDetailsError.NotAllowed ->
                "Couldn't leave this household."
            is HouseholdDetailsError.Network ->
                "Couldn't leave. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    private fun friendlyTransferAdminMessage(error: Throwable): String {
        return when (error) {
            is HouseholdDetailsError.NotAllowed ->
                "Only the admin can transfer administration."
            is HouseholdDetailsError.SameUser ->
                "You are already the admin of this household."
            is HouseholdDetailsError.NotFound ->
                "Member not found. They may have left the household."
            is HouseholdDetailsError.Network ->
                "Couldn't transfer admin. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    private fun isAdminMember(member: HouseholdMember, household: HouseholdDetails?): Boolean {
        val currentUserId = repository.currentUserId()
        return member.role.equals("owner", ignoreCase = true) ||
            (household != null && member.userId == household.createdBy) ||
            (currentUserId != null && member.userId == currentUserId)
    }

    private fun friendlyRemoveMessage(error: Throwable, memberName: String): String {
        val displayName = memberName.ifBlank { "This member" }
        return when (error) {
            is HouseholdDetailsError.NotSettled ->
                "$displayName still has unsettled dues. They must settle up before they can be removed."
            is HouseholdDetailsError.NotAllowed ->
                "Only the admin can remove members."
            is HouseholdDetailsError.NotFound ->
                "Member not found. They may have already been removed."
            is HouseholdDetailsError.Network ->
                "Couldn't remove. Check your connection and try again."
            else ->
                "Something went wrong. Try again."
        }
    }

    private fun friendlyMessage(error: Throwable): String {
        return when (error) {
            is HouseholdDetailsError.NotFound -> "Household not found."
            is HouseholdDetailsError.NotAllowed -> "You don't have access to this household."
            is HouseholdDetailsError.Network -> "No internet connection. Check your network and try again."
            else -> "Something went wrong. Try again."
        }
    }

    class Factory(private val householdId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HouseholdDetailsViewModel(householdId = householdId) as T
        }
    }
}
