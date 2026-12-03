package com.softwarica.splitstay.view.household

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.viewmodel.household.EditHouseholdUiState
import com.softwarica.splitstay.viewmodel.household.HouseholdDetailsUiState

// ── Household Details previews ─────────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsLoadingPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(isLoading = true)
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsDataPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            currentUserId = "user1",
            isAdmin = true,
            household = HouseholdDetails(
                id = "1",
                name = "Roommates KTM",
                inviteCode = "KTM-7248",
                createdBy = "user1",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "user1", name = "Aayush", role = "owner"),
                    HouseholdMember(householdId = "1", userId = "user2", name = "Bikash", role = "member"),
                    HouseholdMember(householdId = "1", userId = "user3", name = "Chhavi", role = "member")
                )
            )
        )
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsErrorPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            errorMessage = "No internet connection. Check your network and try again."
        )
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsEmptyPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            household = null
        )
    )
}

// ── Delete Household previews ──────────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsDangerZonePreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            currentUserId = "user1",
            isAdmin = true,
            household = HouseholdDetails(
                id = "1",
                name = "Roommates KTM",
                inviteCode = "KTM-7248",
                createdBy = "user1",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "user1", name = "Aayush", role = "owner"),
                    HouseholdMember(householdId = "1", userId = "user2", name = "Bikash", role = "member")
                )
            )
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun DeleteDialogPreview() {
    DeleteHouseholdDialog(
        householdName = "Roommates KTM",
        confirmText = "",
        isDeleting = false,
        deleteError = null,
        onConfirmTextChange = {},
        onConfirmDelete = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun DeleteDialogMatchedPreview() {
    DeleteHouseholdDialog(
        householdName = "Roommates KTM",
        confirmText = "Roommates KTM",
        isDeleting = false,
        deleteError = null,
        onConfirmTextChange = {},
        onConfirmDelete = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun DeleteDialogDeletingPreview() {
    DeleteHouseholdDialog(
        householdName = "Roommates KTM",
        confirmText = "Roommates KTM",
        isDeleting = true,
        deleteError = null,
        onConfirmTextChange = {},
        onConfirmDelete = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun DeleteDialogErrorPreview() {
    DeleteHouseholdDialog(
        householdName = "Roommates KTM",
        confirmText = "Roommates KTM",
        isDeleting = false,
        deleteError = "Couldn't delete. Check your connection and try again.",
        onConfirmTextChange = {},
        onConfirmDelete = {},
        onDismiss = {}
    )
}

// ── Edit Household previews ────────────────────────────────────────────────────

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditLoadingPreview() {
    EditHouseholdScreen(
        uiState = EditHouseholdUiState(isLoading = true)
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditFormPreview() {
    EditHouseholdScreen(
        uiState = EditHouseholdUiState(
            isLoading = false,
            name = "Roommates KTM",
            originalName = "Roommates KTM",
            isAdmin = true,
            hasChanges = false
        )
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditNotAdminPreview() {
    EditHouseholdScreen(
        uiState = EditHouseholdUiState(
            isLoading = false,
            isAdmin = false
        )
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditValidationErrorPreview() {
    EditHouseholdScreen(
        uiState = EditHouseholdUiState(
            isLoading = false,
            name = "",
            originalName = "Roommates KTM",
            isAdmin = true,
            hasChanges = true,
            nameError = "Name must not be empty"
        )
    )
}

// ── Member & Visibility previews (non-owner hides invite code card; privacy note + (You)) ──

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailsNonAdminMemberViewPreview() {
    HouseholdDetailsScreen(
        uiState = HouseholdDetailsUiState(
            isLoading = false,
            currentUserId = "user2",
            isAdmin = false,
            household = HouseholdDetails(
                id = "1",
                name = "Roommates KTM",
                inviteCode = "KTM-7248",
                createdBy = "user1",
                members = listOf(
                    HouseholdMember(householdId = "1", userId = "user1", name = "Aayush", role = "owner"),
                    HouseholdMember(householdId = "1", userId = "user2", name = "Bikash", role = "member"),
                    HouseholdMember(householdId = "1", userId = "user3", name = "Chhavi", role = "member"),
                    HouseholdMember(householdId = "1", userId = "user4", name = "Unknown", role = "member")
                )
            )
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun RemoveMemberDialogPreview() {
    RemoveMemberDialog(
        memberName = "Bikash",
        isRemoving = false,
        removeError = null,
        onConfirmRemove = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun RemoveMemberDialogRemovingPreview() {
    RemoveMemberDialog(
        memberName = "Bikash",
        isRemoving = true,
        removeError = null,
        onConfirmRemove = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun RemoveMemberDialogNotSettledErrorPreview() {
    RemoveMemberDialog(
        memberName = "Bikash",
        isRemoving = false,
        removeError = "Bikash still has unsettled dues. They must settle up before they can be removed.",
        onConfirmRemove = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun RemoveMemberDialogNetworkErrorPreview() {
    RemoveMemberDialog(
        memberName = "Bikash",
        isRemoving = false,
        removeError = "Couldn't remove. Check your connection and try again.",
        onConfirmRemove = {},
        onDismiss = {}
    )
}

// ── Transfer Admin previews ────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun TransferAdminDialogPreview() {
    TransferAdminDialog(
        memberName = "Bikash",
        isTransferring = false,
        transferError = null,
        onConfirmTransfer = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun TransferAdminDialogTransferringPreview() {
    TransferAdminDialog(
        memberName = "Bikash",
        isTransferring = true,
        transferError = null,
        onConfirmTransfer = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun TransferAdminDialogErrorPreview() {
    TransferAdminDialog(
        memberName = "Bikash",
        isTransferring = false,
        transferError = "Couldn't transfer admin. Check your connection and try again.",
        onConfirmTransfer = {},
        onDismiss = {}
    )
}

// ── Leave Household previews ───────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun LeaveHouseholdDialogPreview() {
    LeaveHouseholdDialog(
        householdName = "Roommates KTM",
        isLeaving = false,
        leaveError = null,
        onConfirmLeave = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun LeaveHouseholdDialogLeavingPreview() {
    LeaveHouseholdDialog(
        householdName = "Roommates KTM",
        isLeaving = true,
        leaveError = null,
        onConfirmLeave = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun LeaveHouseholdDialogUnsettledErrorPreview() {
    LeaveHouseholdDialog(
        householdName = "Roommates KTM",
        isLeaving = false,
        leaveError = "You still have unsettled dues.",
        onConfirmLeave = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun LeaveHouseholdDialogOwnerErrorPreview() {
    LeaveHouseholdDialog(
        householdName = "Roommates KTM",
        isLeaving = false,
        leaveError = "Transfer admin first.",
        onConfirmLeave = {},
        onDismiss = {}
    )
}

// ── Renew Invite Code previews ─────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun RenewInviteCodeDialogPreview() {
    RenewInviteCodeDialog(
        isRenewing = false,
        renewError = null,
        onConfirmRenew = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun RenewInviteCodeDialogRenewingPreview() {
    RenewInviteCodeDialog(
        isRenewing = true,
        renewError = null,
        onConfirmRenew = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun RenewInviteCodeDialogErrorPreview() {
    RenewInviteCodeDialog(
        isRenewing = false,
        renewError = "Only the admin can renew the code.",
        onConfirmRenew = {},
        onDismiss = {}
    )
}
