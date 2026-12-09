package com.softwarica.splitstay.view.household

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.HouseholdDetails
import com.softwarica.splitstay.model.HouseholdMember
import com.softwarica.splitstay.viewmodel.household.HouseholdDetailsUiState
import com.softwarica.splitstay.viewmodel.household.HouseholdDetailsViewModel
import kotlinx.coroutines.launch

// ── Route (stateful wrapper) ───────────────────────────────────────────────────

@Composable
fun HouseholdDetailsRoute(
    householdId: String,
    onBackClick: () -> Unit = {},
    onEditClick: (String) -> Unit = {},
    onExpenseHistoryClick: (String) -> Unit = {},
    onHouseholdDeleted: () -> Unit = {},
    onHouseholdLeft: () -> Unit = {}
) {
    val viewModel: HouseholdDetailsViewModel = viewModel(
        factory = HouseholdDetailsViewModel.Factory(householdId)
    )

    val uiState by viewModel.uiState.collectAsState()

    // Navigate to home when household is successfully deleted
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onHouseholdDeleted()
        }
    }

    // Navigate to home when member leaves the household
    LaunchedEffect(uiState.hasLeft) {
        if (uiState.hasLeft) {
            onHouseholdLeft()
        }
    }

    // Refresh every time the screen comes back into view (skip initial resume since ViewModel.init loads)
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasResumedOnce by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasResumedOnce) {
                    viewModel.refresh()
                } else {
                    hasResumedOnce = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    HouseholdDetailsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onEditClick = { onEditClick(householdId) },
        onRetryClick = { viewModel.refresh() },
        onDeleteClick = viewModel::onDeleteClick,
        onConfirmTextChange = viewModel::onConfirmTextChange,
        onConfirmDelete = viewModel::onConfirmDelete,
        onDismissDeleteDialog = viewModel::onDismissDialog,
        onRemoveMemberClick = viewModel::onRemoveClick,
        onConfirmRemoveMember = viewModel::onConfirmRemove,
        onDismissRemoveDialog = viewModel::onDismissRemoveDialog,
        onRemovedMessageShown = viewModel::onRemovedMessageShown,
        onMakeAdminClick = viewModel::onMakeAdminClick,
        onConfirmTransferAdmin = viewModel::onConfirmTransferAdmin,
        onDismissTransferAdminDialog = viewModel::onDismissTransferAdminDialog,
        onTransferAdminMessageShown = viewModel::onTransferAdminMessageShown,
        onLeaveClick = viewModel::onLeaveClick,
        onConfirmLeave = viewModel::onConfirmLeave,
        onDismissLeaveDialog = viewModel::onDismissLeaveDialog,
        onExpenseHistoryClick = { onExpenseHistoryClick(householdId) },
        onRenewCodeClick = viewModel::onRenewCodeClick,
        onConfirmRenewCode = viewModel::onConfirmRenewCode,
        onDismissRenewCodeDialog = viewModel::onDismissRenewCodeDialog,
        onRenewCodeMessageShown = viewModel::onRenewCodeMessageShown
    )
}

// ── Screen (stateless) ─────────────────────────────────────────────────────────

@Composable
fun HouseholdDetailsScreen(
    uiState: HouseholdDetailsUiState,
    onBackClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onConfirmTextChange: (String) -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onDismissDeleteDialog: () -> Unit = {},
    onRemoveMemberClick: (HouseholdMember) -> Unit = {},
    onConfirmRemoveMember: () -> Unit = {},
    onDismissRemoveDialog: () -> Unit = {},
    onRemovedMessageShown: () -> Unit = {},
    onMakeAdminClick: (HouseholdMember) -> Unit = {},
    onConfirmTransferAdmin: () -> Unit = {},
    onDismissTransferAdminDialog: () -> Unit = {},
    onTransferAdminMessageShown: () -> Unit = {},
    onLeaveClick: () -> Unit = {},
    onConfirmLeave: () -> Unit = {},
    onDismissLeaveDialog: () -> Unit = {},
    onExpenseHistoryClick: () -> Unit = {},
    onRenewCodeClick: () -> Unit = {},
    onConfirmRenewCode: () -> Unit = {},
    onDismissRenewCodeDialog: () -> Unit = {},
    onRenewCodeMessageShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.removedMessage) {
        val message = uiState.removedMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onRemovedMessageShown()
        }
    }

    LaunchedEffect(uiState.transferAdminMessage) {
        val message = uiState.transferAdminMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onTransferAdminMessageShown()
        }
    }

    LaunchedEffect(uiState.renewCodeMessage) {
        val message = uiState.renewCodeMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onRenewCodeMessageShown()
        }
    }

    // ── Delete confirmation dialog ───────────────────────────────────────────
    if (uiState.showDeleteDialog && uiState.household != null) {
        DeleteHouseholdDialog(
            householdName = uiState.household.name,
            confirmText = uiState.confirmText,
            isDeleting = uiState.isDeleting,
            deleteError = uiState.deleteError,
            onConfirmTextChange = onConfirmTextChange,
            onConfirmDelete = onConfirmDelete,
            onDismiss = onDismissDeleteDialog
        )
    }

    // ── Remove member confirmation dialog ────────────────────────────────────
    val memberToRemove = uiState.memberToRemove
    if (memberToRemove != null) {
        RemoveMemberDialog(
            memberName = memberToRemove.name,
            isRemoving = uiState.isRemoving,
            removeError = uiState.removeError,
            onConfirmRemove = onConfirmRemoveMember,
            onDismiss = onDismissRemoveDialog
        )
    }

    // ── Transfer admin confirmation dialog ───────────────────────────────────
    val memberToMakeAdmin = uiState.memberToMakeAdmin
    if (memberToMakeAdmin != null) {
        TransferAdminDialog(
            memberName = memberToMakeAdmin.name,
            isTransferring = uiState.isTransferringAdmin,
            transferError = uiState.transferAdminError,
            onConfirmTransfer = onConfirmTransferAdmin,
            onDismiss = onDismissTransferAdminDialog
        )
    }

    // ── Leave household confirmation dialog ──────────────────────────────────
    if (uiState.showLeaveDialog && uiState.household != null) {
        LeaveHouseholdDialog(
            householdName = uiState.household.name,
            isLeaving = uiState.isLeaving,
            leaveError = uiState.leaveError,
            onConfirmLeave = onConfirmLeave,
            onDismiss = onDismissLeaveDialog
        )
    }

    // ── Renew invite code confirmation dialog ────────────────────────────────
    if (uiState.showRenewCodeDialog) {
        RenewInviteCodeDialog(
            isRenewing = uiState.isRenewingCode,
            renewError = uiState.renewCodeError,
            onConfirmRenew = onConfirmRenewCode,
            onDismiss = onDismissRenewCodeDialog
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ScreenBackground)
                .statusBarsPadding()
                .imePadding()
        ) {
            // ── Top bar ─────────────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = BackArrowIcon,
                        contentDescription = "Back",
                        tint = TitleColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Household details",
                    color = TitleColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )

                // Edit action — visible only to admin
                if (uiState.isAdmin) {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = EditIcon,
                            contentDescription = "Edit",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // ── Content ─────────────────────────────────────────────────────────────
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryGreen,
                            modifier = Modifier.size(40.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.errorMessage,
                                color = SubtitleGray,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetryClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Try again",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                uiState.hasLeft || uiState.isDeleted -> {
                    Box(modifier = Modifier.fillMaxSize())
                }

                uiState.household == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No household found.",
                            color = SubtitleGray,
                            fontSize = 15.sp
                        )
                    }
                }

                else -> {
                    HouseholdDetailsContent(
                        household = uiState.household,
                        currentUserId = uiState.currentUserId,
                        isAdmin = uiState.isAdmin,
                        onDeleteClick = onDeleteClick,
                        onLeaveClick = onLeaveClick,
                        onExpenseHistoryClick = onExpenseHistoryClick,
                        onRemoveMemberClick = onRemoveMemberClick,
                        onMakeAdminClick = onMakeAdminClick,
                        onRenewCodeClick = onRenewCodeClick,
                        onCopyInviteCode = { code ->
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Invite code", code))
                            scope.launch {
                                snackbarHostState.showSnackbar("Invite code copied")
                            }
                        },
                        onShareInviteCode = { name, code ->
                            val householdLabel = name.ifBlank { "our household" }
                            val shareText = "Join $householdLabel on SplitStay with invite code $code"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share invite code"))
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = TitleColor,
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

// ── Main content ───────────────────────────────────────────────────────────────

@Composable
private fun HouseholdDetailsContent(
    household: HouseholdDetails,
    currentUserId: String? = null,
    isAdmin: Boolean,
    onDeleteClick: () -> Unit = {},
    onLeaveClick: () -> Unit = {},
    onExpenseHistoryClick: () -> Unit = {},
    onRemoveMemberClick: (HouseholdMember) -> Unit = {},
    onMakeAdminClick: (HouseholdMember) -> Unit = {},
    onRenewCodeClick: () -> Unit = {},
    onCopyInviteCode: (String) -> Unit = {},
    onShareInviteCode: (String, String) -> Unit = { _, _ -> }
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // ── Household info card ─────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .padding(20.dp)
        ) {
            // House icon in soft green circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = PrimaryGreen.copy(alpha = 0.1f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HomeIcon,
                    contentDescription = "Household",
                    tint = PrimaryGreen,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = household.name,
                color = TitleColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            val adminName = household.members
                .firstOrNull {
                    it.userId == household.createdBy || it.role.equals("owner", ignoreCase = true)
                }
                ?.name
                ?.takeIf { it.isNotBlank() }

            if (adminName != null) {
                Text(
                    text = "Admin: $adminName",
                    color = TitleColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Member count
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = PersonIcon,
                    contentDescription = null,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${household.members.size} / 8 members",
                    color = SubtitleGray,
                    fontSize = 13.sp
                )
            }

            if (isAdmin && household.inviteCode.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryGreen.copy(alpha = 0.08f))
                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Invite code",
                                color = SubtitleGray,
                                fontSize = 11.sp
                            )
                            Text(
                                text = household.inviteCode,
                                color = PrimaryGreen,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onCopyInviteCode(household.inviteCode) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy invite code",
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onShareInviteCode(household.name, household.inviteCode) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share invite code",
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Renew code action — visible only to the household owner
                    if (isAdmin) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onRenewCodeClick)
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = PrimaryGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Renew code",
                                color = PrimaryGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Members section ─────────────────────────────────────────────────
        Text(
            text = "MEMBERS",
            color = PrimaryGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Household records are visible to active members only. Emails and invite codes are hidden.",
            color = SubtitleGray,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        household.members.forEach { member ->
            val isMemberAdmin = member.role.equals("owner", ignoreCase = true) ||
                    member.userId == household.createdBy
            val isCurrentUser = currentUserId != null && member.userId == currentUserId
            val isActionableMember = isAdmin && !isMemberAdmin
            MemberRow(
                member = member,
                isAdminMember = isMemberAdmin,
                isCurrentUser = isCurrentUser,
                canRemove = isActionableMember,
                canMakeAdmin = isActionableMember,
                onRemoveClick = { onRemoveMemberClick(member) },
                onMakeAdminClick = { onMakeAdminClick(member) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (household.members.isEmpty()) {
            Text(
                text = "No members yet.",
                color = SubtitleGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Add member (admin only — opens the share sheet with the invite code) ──
        if (isAdmin && household.inviteCode.isNotBlank()) {
            Button(
                onClick = { onShareInviteCode(household.name, household.inviteCode) },
                enabled = household.members.size < 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add member",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedButton(
            onClick = onExpenseHistoryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryGreen)
        ) {
            Text(
                text = "Expense history",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryGreen
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // ── Danger zone (owner deletes; non-owner member leaves) ──────────────
        if (isAdmin) {
            Text(
                text = "DANGER ZONE",
                color = ErrorRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)
            ) {
                Text(
                    text = "Delete household",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        } else {
            OutlinedButton(
                onClick = onLeaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed)
            ) {
                Text(
                    text = "Leave household",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ── Member row ─────────────────────────────────────────────────────────────────

@Composable
private fun MemberRow(
    member: HouseholdMember,
    isAdminMember: Boolean,
    isCurrentUser: Boolean = false,
    canRemove: Boolean = false,
    canMakeAdmin: Boolean = false,
    onRemoveClick: () -> Unit = {},
    onMakeAdminClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar circle with initial
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (isAdminMember) PrimaryGreen else MemberBadgeBackground,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = member.name.firstOrNull()?.uppercase() ?: "?",
                    color = if (isAdminMember) Color.White else MemberBadgeText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val baseName = member.name.ifBlank { "Unknown" }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = TitleColor, fontWeight = FontWeight.SemiBold)) {
                            append(baseName)
                        }
                        if (isCurrentUser) {
                            withStyle(SpanStyle(color = SubtitleGray, fontWeight = FontWeight.Medium)) {
                                append(" (You)")
                            }
                        }
                    },
                    fontSize = 15.sp
                )
            }

            // Role badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isAdminMember) AdminBadgeBackground else MemberBadgeBackground
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isAdminMember) "Admin" else "Member",
                    color = if (isAdminMember) Color.White else MemberBadgeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Remove action — visible only to owner, never on owner's own row
            if (canRemove) {
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonRemove,
                        contentDescription = "Remove ${member.name.ifBlank { "member" }}",
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Make admin action — visible only to owner, never on owner's own row
        if (canMakeAdmin) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PrimaryGreen.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            color = PrimaryGreen.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onMakeAdminClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = PrimaryGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Make admin",
                        color = PrimaryGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}