package com.softwarica.splitstay.view.repayment

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.ui.theme.SplitStayClayBg
import com.softwarica.splitstay.ui.theme.SplitStayClayFg
import com.softwarica.splitstay.ui.theme.SplitStayMint
import com.softwarica.splitstay.ui.theme.SplitStaySandBg
import com.softwarica.splitstay.ui.theme.SplitStaySandFg
import com.softwarica.splitstay.ui.theme.SplitStaySlateBg
import com.softwarica.splitstay.ui.theme.SplitStaySlateFg
import com.softwarica.splitstay.ui.theme.SplitStayTeal
import com.softwarica.splitstay.view.components.SplitStayHeader
import com.softwarica.splitstay.viewmodel.repayment.RepaymentHistoryViewModel
import com.softwarica.splitstay.viewmodel.repayment.canEditRepayment
import com.softwarica.splitstay.viewmodel.repayment.RepaymentItem
import com.softwarica.splitstay.viewmodel.repayment.RepaymentTab
import com.softwarica.splitstay.viewmodel.repayment.RepaymentUiState
import java.util.Locale

@Composable
fun RepaymentHistoryRoute(
    householdId: String,
    viewModel: RepaymentHistoryViewModel = viewModel(
        key = "repayments_$householdId",
        factory = RepaymentHistoryViewModel.Factory(householdId)
    ),
    onNotificationsClick: () -> Unit = {},
    onHouseholdSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onEditRepaymentClick: (RepaymentItem) -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            Toast.makeText(
                context,
                message,
                Toast.LENGTH_SHORT
            ).show()

            viewModel.onSnackbarShown()
        }
    }

    RepaymentHistoryScreen(
        state = state,
        onRetryClick = viewModel::load,
        onRetryPendingClick = viewModel::onRetryPendingAction,
        onDismissPendingRetryClick = viewModel::onDismissPendingRetry,
        onMarkPaidClick = viewModel::onMarkPaid,
        onEditClick = onEditRepaymentClick,
        onRemindClick = viewModel::onRemind,
        onApproveClick = viewModel::onApprove,
        onDeclineClick = viewModel::onRejectClick,
        onNotificationsClick = onNotificationsClick,
        onHouseholdSettingsClick = onHouseholdSettingsClick,
        onProfileClick = onProfileClick,
        onTabSelected = viewModel::onTabSelected,
        onHistoryRefresh = viewModel::loadHistory,
        onRecordClick = viewModel::onRecordClick
    )

    state.recordForm?.let { form ->
        RecordRepaymentDialog(
            state = form,
            isSubmitting = state.isSubmitting,
            onRecipientChange = viewModel::onRecipientChange,
            onAmountChange = viewModel::onRecordAmountChange,
            onTitleChange = viewModel::onRecordTitleChange,
            onRetryLoad = viewModel::loadRecipients,
            onConfirm = viewModel::onRecordSubmit,
            onDismiss = viewModel::onRecordDismiss
        )
    }

    state.rejectDialog?.let { dialog ->
        RejectRepaymentDialog(
            state = dialog,
            onReasonChange = viewModel::onRejectReasonChange,
            onConfirm = viewModel::onRejectConfirm,
            onDismiss = viewModel::onRejectDismiss
        )
    }
}

internal fun formatNpr(amount: Double): String {
    val pattern = if (amount % 1.0 == 0.0) "%,.0f" else "%,.2f"
    return "NPR " + String.format(Locale.US, pattern, amount)
}

@Composable
fun RepaymentHistoryScreen(
    state: RepaymentUiState,
    onRetryClick: () -> Unit = {},
    onRetryPendingClick: () -> Unit = {},
    onDismissPendingRetryClick: () -> Unit = {},
    onMarkPaidClick: (RepaymentItem) -> Unit = {},
    onEditClick: (RepaymentItem) -> Unit = {},
    onRemindClick: (RepaymentItem) -> Unit = {},
    onApproveClick: (RepaymentItem) -> Unit = {},
    onDeclineClick: (RepaymentItem) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onHouseholdSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onTabSelected: (RepaymentTab) -> Unit = {},
    onHistoryRefresh: () -> Unit = {},
    onRecordClick: () -> Unit = {}
) {
    val hasData = state.youOwe.isNotEmpty() ||
        state.youAreOwed.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SplitStayHeader(
            householdName = state.householdName,
            title = "Repayments",
            userInitials = state.userInitials,
            hasUnreadNotifications = state.hasUnreadNotifications,
            onNotificationsClick = onNotificationsClick,
            onSettingsClick = onHouseholdSettingsClick,
            onProfileClick = onProfileClick
        )

        Spacer(modifier = Modifier.height(8.dp))

        RepaymentTabSwitch(
            selected = state.selectedTab,
            onSelected = onTabSelected
        )

        if (state.selectedTab == RepaymentTab.OPEN) {
            Button(
                onClick = onRecordClick,
                enabled = state.busyItemId == null && !state.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "Record repayment", style = MaterialTheme.typography.labelLarge)
            }
        }

        state.pendingRetry?.let { pending ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(12.dp)
            ) {
                Text(
                    text = pending.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismissPendingRetryClick,
                        enabled = state.busyItemId == null && !state.isSubmitting,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Dismiss", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRetryPendingClick,
                        enabled = state.busyItemId == null && !state.isSubmitting,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Retry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.selectedTab == RepaymentTab.HISTORY -> {
                    PaymentHistoryContent(
                        state = state,
                        onRefreshClick = onHistoryRefresh
                    )
                }

                state.isLoading && !hasData -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                    )
                }

                state.errorMessage != null && !hasData -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onRetryClick,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (state.youOwe.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "You owe",
                                    total = state.youOwe.sumOf { it.amount }
                                )
                            }

                            items(
                                items = state.youOwe,
                                key = { "owe_${it.id}" }
                            ) { item ->
                                RepaymentRow(
                                    item = item,
                                    tintIndex = state.youOwe.indexOf(item),
                                    actionLabel = if (item.awaitingApproval) {
                                        "Awaiting approval"
                                    } else {
                                        "Mark paid"
                                    },
                                    secondaryLabel = if (canEditRepayment(item)) "Edit" else null,
                                    isSecondaryDestructive = false,
                                    isBusy = state.busyItemId == item.id,
                                    enabled = state.busyItemId == null &&
                                        !item.awaitingApproval,
                                    onActionClick = {
                                        onMarkPaidClick(item)
                                    },
                                    onSecondaryClick = {
                                        onEditClick(item)
                                    }
                                )
                            }
                        }

                        if (state.youAreOwed.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "You are owed",
                                    total = state.youAreOwed.sumOf { it.amount }
                                )
                            }

                            items(
                                items = state.youAreOwed,
                                key = { "owed_${it.id}" }
                            ) { item ->
                                RepaymentRow(
                                    item = item,
                                    tintIndex = state.youAreOwed.indexOf(item) +
                                        state.youOwe.size,
                                    actionLabel = if (item.awaitingApproval) {
                                        "Confirm received"
                                    } else {
                                        "Remind"
                                    },
                                    secondaryLabel = if (item.awaitingApproval) {
                                        "Reject"
                                    } else {
                                        null
                                    },
                                    isBusy = state.busyItemId == item.id,
                                    enabled = state.busyItemId == null,
                                    onActionClick = {
                                        if (item.awaitingApproval) {
                                            onApproveClick(item)
                                        } else {
                                            onRemindClick(item)
                                        }
                                    },
                                    onSecondaryClick = {
                                        onDeclineClick(item)
                                    }
                                )
                            }
                        }

                        if (!hasData) {
                            item {
                                Text(
                                    text = "You're all settled up.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp)
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Payments happen outside SplitStay. Marking an item paid updates the household record.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    total: Double
) {
    Column {
        DividerLine()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${formatNpr(total)} total",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private val avatarStyles = listOf(
    SplitStayClayBg to SplitStayClayFg,
    SplitStayMint to SplitStayTeal,
    SplitStaySandBg to SplitStaySandFg,
    SplitStaySlateBg to SplitStaySlateFg
)

@Composable
private fun RepaymentRow(
    item: RepaymentItem,
    tintIndex: Int,
    actionLabel: String,
    secondaryLabel: String? = null,
    isSecondaryDestructive: Boolean = true,
    isBusy: Boolean,
    enabled: Boolean,
    onActionClick: () -> Unit,
    onSecondaryClick: () -> Unit = {}
) {
    val (bg, fg) = avatarStyles[tintIndex % avatarStyles.size]

    Column {
        DividerLine()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (item.isRejected) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = formatNpr(item.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.isRejected) {
                    Text(
                        text = "Rejected",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (isBusy) {
                    Box(
                        modifier = Modifier.height(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                } else {
                    if (secondaryLabel != null) {
                        val secondaryColor = if (isSecondaryDestructive) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        OutlinedButton(
                            onClick = onSecondaryClick,
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, secondaryColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = secondaryColor
                            ),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = secondaryLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    FilledTonalButton(
                        onClick = onActionClick,
                        enabled = enabled,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DividerLine() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.outline
    )
}
