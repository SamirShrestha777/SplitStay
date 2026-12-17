package com.softwarica.splitstay.view.household

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.model.BudgetSummary
import com.softwarica.splitstay.ui.theme.SplitStayClayBg
import com.softwarica.splitstay.ui.theme.SplitStayClayFg
import com.softwarica.splitstay.ui.theme.SplitStaySandBg
import com.softwarica.splitstay.ui.theme.SplitStaySandFg
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.components.SplitStayHeader
import com.softwarica.splitstay.viewmodel.budget.currentBudgetMonth
import com.softwarica.splitstay.viewmodel.budget.formatBudgetMonthName
import com.softwarica.splitstay.viewmodel.budget.formatBudgetNpr
import com.softwarica.splitstay.viewmodel.budget.formatBudgetStatusText
import com.softwarica.splitstay.viewmodel.household.HouseholdOverviewViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun money(value: Double): String =
    if (value % 1.0 == 0.0) "NPR %,.0f".format(Locale.US, value)
    else "NPR %,.2f".format(Locale.US, value)

private fun initialsOf(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

private fun dayLabel(createdAt: String): String {
    val date = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(createdAt.take(19))
    }.getOrNull() ?: return ""

    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time

    return when (dayKey.format(date)) {
        dayKey.format(Date()) -> "Today"
        dayKey.format(yesterday) -> "Yesterday"
        else -> SimpleDateFormat("d MMM", Locale.US).format(date)
    }
}

@Composable
fun HouseholdOverviewRoute(
    householdId: String? = null,
    viewModel: HouseholdOverviewViewModel = viewModel(
        key = "overview_${householdId.orEmpty()}",
        factory = HouseholdOverviewViewModel.Factory(householdId)
    ),
    onNotificationsClick: () -> Unit = {},
    onAddExpenseClick: () -> Unit = {},
    onSettleUpClick: () -> Unit = {},
    onBudgetsClick: () -> Unit = {},
    onReviewRepaymentsClick: () -> Unit = {},
    onSeeAllClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    HouseholdOverviewScreen(
        state = state,
        onRetry = viewModel::load,
        onRetryBudget = viewModel::retryBudget,
        onNotifications = onNotificationsClick,
        onAddExpense = onAddExpenseClick,
        onSettleUp = onSettleUpClick,
        onBudgets = onBudgetsClick,
        onReviewRepayments = onReviewRepaymentsClick,
        onSeeAll = onSeeAllClick
    )
}

@Composable
fun HouseholdOverviewScreen(
    state: HouseholdOverviewUiState,
    onRetry: () -> Unit = {},
    onRetryBudget: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onAddExpense: () -> Unit = {},
    onSettleUp: () -> Unit = {},
    onBudgets: () -> Unit = {},
    onReviewRepayments: () -> Unit = {},
    onSeeAll: () -> Unit = {}
) {
    val firstName = state.userName.trim().substringBefore(' ')
    val greetingTitle = if (firstName.isNotBlank()) "Namaste, $firstName" else "Namaste"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SplitStayHeader(
            householdName = state.householdName,
            title = greetingTitle,
            userInitials = initialsOf(state.userName),
            hasUnreadNotifications = state.hasUnreadNotifications,
            onNotificationsClick = onNotifications
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 24.dp
            )
        ) {
            if (state.isLoading) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            state.errorMessage?.let { message ->
                item {
                    Text(
                        text = "$message Tap to retry.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRetry)
                            .padding(vertical = 16.dp)
                    )
                }
            }

            if (state.householdId == null) {
                if (!state.isLoading && state.errorMessage == null) {
                    item {
                        Text(
                            text = "You haven't joined a household yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                }
            } else {
                item { BalanceCard(state.totalYouOwe, state.totalOwedToYou, onReviewRepayments) }
                item { QuickActions(onAddExpense, onSettleUp, onBudgets) }
                item {
                    BudgetSection(
                        summary = state.budgetSummary ?: BudgetSummary(
                            month = currentBudgetMonth(),
                            amountLimit = state.budgetLimit,
                            spent = state.spentThisMonth
                        ),
                        budgetError = state.budgetError,
                        isBudgetLoading = state.isBudgetLoading,
                        onRetryBudget = onRetryBudget,
                        onManage = onBudgets
                    )
                }
                item {
                    SectionTitle("Recent expenses", "See all", onSeeAll)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
                if (state.recentExpenses.isEmpty() && !state.isLoading) {
                    item {
                        Text(
                            text = "No expenses yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                }
                itemsIndexed(state.recentExpenses) { index, expense -> ExpenseRow(expense, index) }
            }
        }
    }
}

@Composable
private fun BalanceCard(youOwe: Double, owedToYou: Double, onReviewRepayments: () -> Unit) {
    val balance = owedToYou - youOwe
    val headline = when {
        balance < -0.005 -> "You owe ${money(-balance)}"
        balance > 0.005 -> "You are owed ${money(balance)}"
        else -> "You're all settled"
    }
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val faded = onPrimary.copy(alpha = 0.78f)
    val rule = onPrimary.copy(alpha = 0.16f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
            Text(
                text = "Your balance",
                style = MaterialTheme.typography.bodySmall,
                color = faded
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall,
                color = onPrimary
            )
            HorizontalDivider(Modifier.padding(vertical = 16.dp), color = rule)
            Row {
                BalanceColumn("Total you owe", money(youOwe), faded, onPrimary, Modifier.weight(1f))
                BalanceColumn("Total owed to you", money(owedToYou), faded, onPrimary, Modifier.weight(1f))
            }
            HorizontalDivider(Modifier.padding(top = 16.dp), color = rule)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(onClick = onReviewRepayments)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Review repayments",
                    style = MaterialTheme.typography.labelLarge,
                    color = onPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = onPrimary
                )
            }
        }
    }
}

@Composable
private fun BalanceColumn(
    label: String,
    amount: String,
    labelColor: Color,
    amountColor: Color,
    modifier: Modifier
) {
    Column(modifier) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = labelColor)
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = amountColor
        )
    }
}

@Composable
private fun QuickActions(onAddExpense: () -> Unit, onSettleUp: () -> Unit, onBudgets: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        QuickAction("Add expense", Icons.Filled.Add, onAddExpense, Modifier.weight(1f))
        QuickAction("Settle up", Icons.Outlined.SwapHoriz, onSettleUp, Modifier.weight(1f))
        QuickAction("Budgets", Icons.Outlined.AccountBalanceWallet, onBudgets, Modifier.weight(1f))
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(
            icon = icon,
            tileColor = MaterialTheme.colorScheme.primaryContainer,
            iconColor = MaterialTheme.colorScheme.primary,
            size = 48
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun IconTile(icon: ImageVector, tileColor: Color, iconColor: Color, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(tileColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BudgetSection(
    summary: BudgetSummary,
    budgetError: String?,
    isBudgetLoading: Boolean,
    onRetryBudget: () -> Unit,
    onManage: () -> Unit
) {
    val month = formatBudgetMonthName(summary.month)
    val limit = summary.amountLimit
    val accentColor = if (summary.isOverBudget) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val statusText = formatBudgetStatusText(summary)

    Column {
        SectionTitle("$month budget", "Manage", onManage)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Household spending",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row {
                    Text(
                        text = formatBudgetNpr(summary.spent),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.alignByBaseline()
                    )
                    if (summary.hasBudget && limit != null && budgetError == null) {
                        Text(
                            text = " of ${formatBudgetNpr(limit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
                if (summary.hasBudget && budgetError == null) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(summary.progress)
                                .fillMaxHeight()
                                .background(accentColor, CircleShape)
                        )
                    }
                }
            }
            if (summary.hasBudget && budgetError == null) {
                Spacer(Modifier.width(16.dp))
                Text(
                    text = "${(summary.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
            }
        }
        if (budgetError != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Budget load error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = budgetError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRetryBudget,
                    enabled = !isBudgetLoading,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(text = if (isBudgetLoading) "Retrying..." else "Retry")
                }
            }
        } else if (statusText != null) {
            Spacer(Modifier.height(8.dp))
            if (summary.isOverBudget) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = "Over budget warning",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun ExpenseRow(expense: RecentExpenseItem, index: Int) {
    val (icon, tileColor, iconColor) = when (index % 3) {
        0 -> Triple(Icons.Outlined.Home, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
        1 -> Triple(Icons.AutoMirrored.Outlined.ReceiptLong, SplitStaySandBg, SplitStaySandFg)
        else -> Triple(Icons.Outlined.AccountBalanceWallet, SplitStayClayBg, SplitStayClayFg)
    }
    val payer = if (expense.paidByMe) "You" else expense.payerName
    val share = when {
        expense.youOwe > 0 -> "You owe ${money(expense.youOwe)}"
        expense.owedToYou > 0 -> "You are owed ${money(expense.owedToYou)}"
        else -> "Nothing due"
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(icon, tileColor, iconColor, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$payer paid · ${dayLabel(expense.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = money(expense.amount),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = share,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (expense.owedToYou > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HouseholdOverviewOverBudgetPreview() {
    SplitStayTheme {
        HouseholdOverviewScreen(
            HouseholdOverviewUiState(
                householdId = "preview",
                householdName = "Kupondole Flat",
                userName = "Aarav Sharma",
                totalYouOwe = 4875.0,
                totalOwedToYou = 2430.0,
                spentThisMonth = 43500.0,
                budgetLimit = 40000.0,
                recentExpenses = listOf(
                    RecentExpenseItem("1", "March rent", "Priya", false, "2026-03-04T06:00:00", 18000.0, 4500.0, 0.0)
                )
            )
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HouseholdOverviewPreview() {
    SplitStayTheme {
        HouseholdOverviewScreen(
            HouseholdOverviewUiState(
                householdId = "preview",
                householdName = "Kupondole Flat",
                userName = "Aarav Sharma",
                totalYouOwe = 4875.0,
                totalOwedToYou = 2430.0,
                spentThisMonth = 24920.0,
                budgetLimit = 40000.0,
                hasUnreadNotifications = true,
                recentExpenses = listOf(
                    RecentExpenseItem("1", "March rent", "Priya", false, "2026-03-04T06:00:00", 18000.0, 4500.0, 0.0),
                    RecentExpenseItem("2", "WorldLink internet", "Suman", false, "2026-03-03T06:00:00", 1500.0, 375.0, 0.0),
                    RecentExpenseItem("3", "Bhat-Bhateni groceries", "Aarav", true, "2026-03-02T06:00:00", 3240.0, 0.0, 2430.0)
                )
            )
        )
    }
}
