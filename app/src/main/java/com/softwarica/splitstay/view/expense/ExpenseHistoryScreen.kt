package com.softwarica.splitstay.view.expense

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.repository.HouseholdDetailsRepository
import com.softwarica.splitstay.repository.SupabaseClientProvider
import com.softwarica.splitstay.ui.theme.SplitStayClayBg
import com.softwarica.splitstay.ui.theme.SplitStayClayFg
import com.softwarica.splitstay.ui.theme.SplitStayMint
import com.softwarica.splitstay.ui.theme.SplitStaySandBg
import com.softwarica.splitstay.ui.theme.SplitStaySandFg
import com.softwarica.splitstay.ui.theme.SplitStaySlateBg
import com.softwarica.splitstay.ui.theme.SplitStaySlateFg
import com.softwarica.splitstay.ui.theme.SplitStayTeal
import com.softwarica.splitstay.view.components.SplitStayHeader
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryRowUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryUiState
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryViewModel
import io.github.jan.supabase.auth.auth

/** Second line under the amount, e.g. "You owe NPR 4,500", "You are owed NPR 2,430", "Settled". */
data class ExpenseRowStatus(
    val text: String,
    val kind: Kind
) {
    enum class Kind { OWE, OWED, SETTLED }
}

@Composable
fun ExpenseHistoryRoute(
    householdId: String,
    viewModel: ExpenseHistoryViewModel = viewModel(
        key = "expenses_$householdId",
        factory = ExpenseHistoryViewModel.Factory(householdId)
    ),
    headerRefreshKey: Int = 0,
    hasUnreadNotifications: Boolean = false,
    onSettingsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onAddExpenseClick: (String) -> Unit = {},
    onExpenseClick: (String, String) -> Unit = { _, _ -> },
    onEditExpenseClick: (String, String) -> Unit = { _, _ -> },
    onDeleteExpenseClick: (String, String) -> Unit = { _, _ -> }
) {
    val uiState by viewModel.uiState.collectAsState()

    val detailsRepo = remember { HouseholdDetailsRepository() }
    var householdName by rememberSaveable(householdId) { mutableStateOf("") }
    var userInitials by rememberSaveable(householdId) { mutableStateOf("") }

    LaunchedEffect(householdId, headerRefreshKey) {
        detailsRepo.getHouseholdDetails(householdId).onSuccess { details ->
            householdName = details.name
            val myId = detailsRepo.currentUserId()
            val myName = details.members.firstOrNull { it.userId == myId }?.name
            userInitials = initialsFor(myName).ifBlank { emailInitial() }
        }
    }

    ExpenseHistoryScreen(
        uiState = uiState,
        householdName = householdName,
        userInitials = userInitials,
        hasUnreadNotifications = hasUnreadNotifications,
        onSettingsClick = onSettingsClick,
        onReloadClick = { viewModel.reload() },
        onNotificationsClick = onNotificationsClick,
        onProfileClick = onProfileClick,
        onRetryClick = { viewModel.reload() },
        onLoadMore = viewModel::loadMore,
        onRetryLoadMoreClick = viewModel::retryLoadMore,
        onAddExpenseClick = { onAddExpenseClick(householdId) },
        onExpenseClick = { expenseId -> onExpenseClick(householdId, expenseId) },
        onEditClick = { expenseId -> onEditExpenseClick(householdId, expenseId) },
        onDeleteClick = { expenseId -> onDeleteExpenseClick(householdId, expenseId) },
        onSnackbarShown = viewModel::onSnackbarMessageShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseHistoryScreen(
    uiState: ExpenseHistoryUiState,
    householdName: String = "",
    userInitials: String = "",
    hasUnreadNotifications: Boolean = false,
    rowStatus: (ExpenseHistoryRowUi) -> ExpenseRowStatus? = { null },
    listState: LazyListState = rememberLazyListState(),
    onReloadClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetryLoadMoreClick: () -> Unit = {},
    onAddExpenseClick: () -> Unit = {},
    onExpenseClick: (String) -> Unit = {},
    onEditClick: (String) -> Unit = onExpenseClick,
    onDeleteClick: (String) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onSnackbarShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var filter by rememberSaveable { mutableIntStateOf(FILTER_ALL) }

    val visibleExpenses = remember(uiState.expenses, filter, rowStatus) {
        when (filter) {
            FILTER_PAID -> uiState.expenses.filter { it.canEdit }
            FILTER_OWE -> uiState.expenses.filter {
                rowStatus(it)?.kind == ExpenseRowStatus.Kind.OWE
            }
            else -> uiState.expenses
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onSnackbarShown()
        }
    }

    val shouldLoadMore by remember(
        uiState.hasMore,
        uiState.isLoadingMore,
        uiState.isRefreshing,
        uiState.loadMoreError
    ) {
        derivedStateOf {
            if (!uiState.hasMore ||
                uiState.isLoadingMore ||
                uiState.isRefreshing ||
                uiState.loadMoreError != null
            ) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val totalItems = layoutInfo.totalItemsCount
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                totalItems > 0 && lastVisibleIndex >= totalItems - 5
            }
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SplitStayHeader(
            householdName = householdName,
            title = "Expenses",
            userInitials = userInitials,
            hasUnreadNotifications = hasUnreadNotifications,
            onNotificationsClick = onNotificationsClick,
            onSettingsClick = onSettingsClick,
            onProfileClick = onProfileClick
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                label = "All",
                selected = filter == FILTER_ALL,
                onClick = { filter = FILTER_ALL }
            )
            FilterChip(
                label = "You paid",
                selected = filter == FILTER_PAID,
                onClick = { filter = FILTER_PAID }
            )
            FilterChip(
                label = "You owe",
                selected = filter == FILTER_OWE,
                onClick = { filter = FILTER_OWE }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "RECENT",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                uiState.isLoading && uiState.expenses.isEmpty() -> {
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

                uiState.errorMessage != null && uiState.expenses.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = uiState.errorMessage,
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
                }

                uiState.expenses.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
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
                                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No expenses yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Shared household expenses will show up here newest first.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onAddExpenseClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = "Add expense",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                else -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onReloadClick,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScrollbar(
                                    state = listState,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                ),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            if (visibleExpenses.isEmpty()) {
                                item(key = "no_match") {
                                    Text(
                                        text = "No expenses match this filter.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 24.dp)
                                    )
                                }
                            }

                            itemsIndexed(
                                items = visibleExpenses,
                                key = { _, item -> item.id }
                            ) { index, expense ->
                                ExpenseHistoryRow(
                                    item = expense,
                                    status = rowStatus(expense),
                                    tintIndex = index,
                                    onClick = { onExpenseClick(expense.id) },
                                    onLongClick = if (expense.canEdit) {
                                        { onDeleteClick(expense.id) }
                                    } else {
                                        null
                                    },
                                    onEditClick = { onEditClick(expense.id) },
                                    onDeleteClick = { onDeleteClick(expense.id) }
                                )
                            }

                            if (uiState.isLoadingMore) {
                                item(key = "loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                }
                            } else if (uiState.loadMoreError != null) {
                                item(key = "load_more_error") {
                                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                                        LoadMoreErrorFooter(
                                            message = uiState.loadMoreError,
                                            onRetryClick = onRetryLoadMoreClick
                                        )
                                    }
                                }
                            } else if (!uiState.hasMore) {
                                item(key = "add_another") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 16.dp)
                                            .height(52.dp)
                                            .dashedBorder(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                14.dp
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = onAddExpenseClick),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Add another expense",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.expenses.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddExpenseClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 16.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = "Add expense",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

private fun initialsFor(name: String?): String {
    val clean = name?.trim().orEmpty()
    if (clean.isEmpty() || clean.equals("Unknown", ignoreCase = true)) return ""
    return clean.split(Regex("\\s+"))
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
}

private fun emailInitial(): String =
    SupabaseClientProvider.client.auth.currentUserOrNull()
        ?.email
        ?.firstOrNull()
        ?.uppercaseChar()
        ?.toString()
        .orEmpty()

private const val FILTER_ALL = 0
private const val FILTER_PAID = 1
private const val FILTER_OWE = 2

private data class TileStyle(
    val icon: ImageVector,
    val background: Color,
    val tint: Color
)

private val tileStyles = listOf(
    TileStyle(Icons.Outlined.Home, SplitStayMint, SplitStayTeal),
    TileStyle(Icons.AutoMirrored.Outlined.ReceiptLong, SplitStaySandBg, SplitStaySandFg),
    TileStyle(Icons.Outlined.AccountBalanceWallet, SplitStayClayBg, SplitStayClayFg),
    TileStyle(Icons.AutoMirrored.Outlined.ReceiptLong, SplitStaySlateBg, SplitStaySlateFg)
)

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpenseHistoryRow(
    item: ExpenseHistoryRowUi,
    status: ExpenseRowStatus?,
    tintIndex: Int,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val style = tileStyles[tintIndex % tileStyles.size]
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = true,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(style.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.payerName} paid · ${item.formattedDateTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = item.formattedAmount,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
                if (status != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = status.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.kind == ExpenseRowStatus.Kind.OWED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                }
            }

            // Fixed-width trailing slot keeps amount edges aligned across editable and non-editable rows.
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (item.canEdit) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Expense options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEditClick()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun LoadMoreErrorFooter(
    message: String,
    onRetryClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        OutlinedButton(
            onClick = onRetryClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Retry",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
        )
    )
}

private fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    color: Color = Color.Gray.copy(alpha = 0.7f)
): Modifier = composed {
    val scrolling = state.isScrollInProgress
    val alpha by animateFloatAsState(
        targetValue = if (scrolling) 1f else 0f,
        animationSpec = tween(durationMillis = if (scrolling) 100 else 600),
        label = "scrollbarAlpha"
    )

    drawWithContent {
        drawContent()

        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visible = info.visibleItemsInfo

        if (alpha > 0f && total > 0 && visible.isNotEmpty() && visible.size < total) {
            val viewport = size.height
            val avgItem = visible.sumOf { it.size }.toFloat() / visible.size
            val content = avgItem * total
            val offset = state.firstVisibleItemIndex * avgItem +
                state.firstVisibleItemScrollOffset

            val thumbHeight = (viewport / content * viewport).coerceAtLeast(24.dp.toPx())
            val thumbTop = (offset / content * viewport)
                .coerceIn(0f, viewport - thumbHeight)

            drawRoundRect(
                color = color,
                topLeft = Offset(size.width - width.toPx() - 2.dp.toPx(), thumbTop),
                size = Size(width.toPx(), thumbHeight),
                cornerRadius = CornerRadius(width.toPx() / 2),
                alpha = alpha
            )
        }
    }
}
