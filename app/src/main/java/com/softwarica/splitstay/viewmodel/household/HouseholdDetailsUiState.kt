package com.softwarica.splitstay.viewmodel.household

import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember

/**
 * UI state for the Household Details screen.
 */
data class HouseholdDetailsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val household: HouseholdDetails? = null,
    val currentUserId: String? = null,
    val isAdmin: Boolean = false,

    // ── Delete household state ──────────────────────────────────────────────
    val showDeleteDialog: Boolean = false,
    val confirmText: String = "",
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
    val isDeleted: Boolean = false,

    // ── Remove member state ─────────────────────────────────────────────────
    val memberToRemove: HouseholdMember? = null,
    val isRemoving: Boolean = false,
    val removeError: String? = null,
    val removedMessage: String? = null,

    // ── Transfer admin state ────────────────────────────────────────────────
    val memberToMakeAdmin: HouseholdMember? = null,
    val isTransferringAdmin: Boolean = false,
    val transferAdminError: String? = null,
    val transferAdminMessage: String? = null,

    // ── Leave household state ───────────────────────────────────────────────
    val showLeaveDialog: Boolean = false,
    val isLeaving: Boolean = false,
    val leaveError: String? = null,
    val hasLeft: Boolean = false,

    // ── Expense feedback state ──────────────────────────────────────────────
    val expenseAddedMessage: String? = null,

    // ── Renew invite code state ─────────────────────────────────────────────
    val showRenewCodeDialog: Boolean = false,
    val isRenewingCode: Boolean = false,
    val renewCodeError: String? = null,
    val renewCodeMessage: String? = null
)
