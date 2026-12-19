package com.softwarica.splitstay.view.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.BudgetSummary
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.components.SplitStayHeader
import com.softwarica.splitstay.viewmodel.budget.BudgetStatus
import com.softwarica.splitstay.viewmodel.budget.BudgetUiState
import com.softwarica.splitstay.viewmodel.budget.BudgetViewModel
import com.softwarica.splitstay.viewmodel.budget.formatBudgetMonthLabel
import com.softwarica.splitstay.viewmodel.budget.formatBudgetNpr
import com.softwarica.splitstay.viewmodel.budget.formatBudgetStatusText
import java.time.YearMonth

@Composable
fun BudgetsRoute(
    householdId: String,
    viewModel: BudgetViewModel = viewModel(
        key = "budgets_$householdId",
        factory = BudgetViewModel.Factory(householdId)
    ),
    householdName: String = "",
    userInitials: String = "",
    hasUnreadNotifications: Boolean = false,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null,
    onCreateBudget: (YearMonth) -> Unit = {},
    onEditBudget: (YearMonth, Double) -> Unit = { _, _ -> }
) {
    val uiState by viewModel.uiState.collectAsState()

    BudgetsScreen(
        uiState = uiState,
        householdName = householdName,
        userInitials = userInitials,
        hasUnreadNotifications = hasUnreadNotifications,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onRetryClick = viewModel::retry,
        onCreateBudget = { onCreateBudget(uiState.selectedMonth) },
        onEditBudget = { amount -> onEditBudget(uiState.selectedMonth, amount) },
        onNotificationsClick = onNotificationsClick,
        onSettingsClick = onSettingsClick,
        onProfileClick = onProfileClick
    )
}

@Composable
fun BudgetsScreen(
    uiState: BudgetUiState,
    householdName: String = "",
    userInitials: String = "",
    hasUnreadNotifications: Boolean = false,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onCreateBudget: () -> Unit = {},
    onEditBudget: (Double) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SplitStayHeader(
            householdName = householdName,
            title = "Budgets",
            userInitials = userInitials,
            hasUnreadNotifications = hasUnreadNotifications,
            onNotificationsClick = onNotificationsClick,
            onSettingsClick = onSettingsClick,
            onProfileClick = onProfileClick
        )

        Spacer(modifier = Modifier.height(8.dp))

        MonthSelectorRow(
            monthLabel = formatBudgetMonthLabel(uiState.selectedMonth),
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (val status = uiState.status) {
                BudgetStatus.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 3.dp
                        )
                    }
                }

                is BudgetStatus.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetryClick,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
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
                }

                is BudgetStatus.Content -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        BudgetContentCard(summary = status.summary)

                        if (uiState.isOwner) {
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { onEditBudget(status.summary.amountLimit ?: 0.0) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "Edit budget",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                BudgetStatus.EmptyOwner -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyBudgetCard(
                            title = "No budget set",
                            description = "Set a monthly spending limit for ${formatBudgetMonthLabel(uiState.selectedMonth)} so everyone can track household expenses.",
                            showCreateButton = true,
                            onCreateBudget = onCreateBudget
                        )
                    }
                }

                BudgetStatus.EmptyMember -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyBudgetCard(
                            title = "No budget set",
                            description = "The household admin has not set a budget for ${formatBudgetMonthLabel(uiState.selectedMonth)} yet.",
                            showCreateButton = false,
                            onCreateBudget = onCreateBudget
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthSelectorRow(
    monthLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun BudgetContentCard(summary: BudgetSummary) {
    val limit = summary.amountLimit ?: 0.0
    val accentColor = if (summary.isOverBudget) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(20.dp)
    ) {
        Text(
            text = "Monthly budget",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = formatBudgetNpr(limit),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(summary.progress)
                    .fillMaxHeight()
                    .background(accentColor, CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${(summary.progress * 100).toInt()}% used",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
            if (summary.isOverBudget) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = "Over budget warning",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatBudgetStatusText(summary).orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = MaterialTheme.colorScheme.outline
        )

        BudgetMetricRow(
            label = "Budget limit",
            value = formatBudgetNpr(limit),
            valueColor = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        BudgetMetricRow(
            label = "Spent this month",
            value = formatBudgetNpr(summary.spent),
            valueColor = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (summary.isOverBudget) {
            BudgetMetricRow(
                label = "Over budget",
                value = formatBudgetNpr(summary.overAmount),
                valueColor = MaterialTheme.colorScheme.error
            )
        } else {
            BudgetMetricRow(
                label = "Remaining",
                value = formatBudgetNpr(summary.remaining),
                valueColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BudgetMetricRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun EmptyBudgetCard(
    title: String,
    description: String,
    showCreateButton: Boolean,
    onCreateBudget: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = "Budget",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (showCreateButton) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onCreateBudget,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Create budget",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BudgetsContentPreview() {
    SplitStayTheme {
        BudgetsScreen(
            uiState = BudgetUiState(
                selectedMonth = YearMonth.of(2026, 12),
                status = BudgetStatus.Content(
                    BudgetSummary(
                        month = YearMonth.of(2026, 12),
                        amountLimit = 40000.0,
                        spent = 24920.0
                    )
                ),
                isOwner = true
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS",
            hasUnreadNotifications = true
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BudgetsOverBudgetPreview() {
    SplitStayTheme {
        BudgetsScreen(
            uiState = BudgetUiState(
                selectedMonth = YearMonth.of(2026, 12),
                status = BudgetStatus.Content(
                    BudgetSummary(
                        month = YearMonth.of(2026, 12),
                        amountLimit = 20000.0,
                        spent = 24920.0
                    )
                ),
                isOwner = false
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS"
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun BudgetsEmptyOwnerPreview() {
    SplitStayTheme {
        BudgetsScreen(
            uiState = BudgetUiState(
                selectedMonth = YearMonth.of(2026, 12),
                status = BudgetStatus.EmptyOwner,
                isOwner = true
            ),
            householdName = "Kupondole Flat",
            userInitials = "AS"
        )
    }
}