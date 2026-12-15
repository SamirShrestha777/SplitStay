package com.softwarica.splitstay.view.expense

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.view.household.CardBackground
import com.softwarica.splitstay.view.household.ErrorRed
import com.softwarica.splitstay.view.household.InputBorder
import com.softwarica.splitstay.view.household.PrimaryGreen
import com.softwarica.splitstay.view.household.ScreenBackground
import com.softwarica.splitstay.view.household.SubtitleGray
import com.softwarica.splitstay.view.household.TitleColor
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryRowUi
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryUiState
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryViewModel

@Composable
fun ExpenseHistoryRoute(
    householdId: String,
    expenseAddedSignal: Int = 0,
    expenseUpdatedSignal: Int = 0,
    onBackClick: () -> Unit = {},
    onAddExpenseClick: (String) -> Unit = {},
    onExpenseClick: (String, String) -> Unit = { _, _ -> },
    onDeleteExpenseClick: (String, String) -> Unit = { _, _ -> }
) {
    val viewModel: ExpenseHistoryViewModel = viewModel(
        factory = ExpenseHistoryViewModel.Factory(householdId)
    )
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(expenseAddedSignal) {
        if (expenseAddedSignal > 0) {
            viewModel.onExpenseAdded()
        }
    }

    LaunchedEffect(expenseUpdatedSignal) {
        if (expenseUpdatedSignal > 0) {
            viewModel.onExpenseUpdated()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasResumedOnce by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasResumedOnce) {
                    viewModel.onResumeRefresh()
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

    ExpenseHistoryScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onReloadClick = { viewModel.reload() },
        onRetryClick = { viewModel.reload() },
        onLoadMore = viewModel::loadMore,
        onRetryLoadMoreClick = viewModel::retryLoadMore,
        onAddExpenseClick = { onAddExpenseClick(householdId) },
        onExpenseClick = { expenseId -> onExpenseClick(householdId, expenseId) },
        onDeleteClick = { expenseId -> onDeleteExpenseClick(householdId, expenseId) },
        onSnackbarShown = viewModel::onSnackbarMessageShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseHistoryScreen(
    uiState: ExpenseHistoryUiState,
    onBackClick: () -> Unit = {},
    onReloadClick: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetryLoadMoreClick: () -> Unit = {},
    onAddExpenseClick: () -> Unit = {},
    onExpenseClick: (String) -> Unit = {},
    onDeleteClick: (String) -> Unit = {},
    onSnackbarShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TitleColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Expense history",
                    color = TitleColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )

                IconButton(
                    onClick = onReloadClick,
                    enabled = !uiState.isLoading && !uiState.isRefreshing,
                    modifier = Modifier.size(40.dp)
                ) {
                    if (uiState.isRefreshing) {
                        CircularProgressIndicator(
                            color = PrimaryGreen,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reload",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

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
                                color = PrimaryGreen,
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 3.dp
                            )
                        }
                    }

                    uiState.errorMessage != null && uiState.expenses.isEmpty() -> {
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
                                        text = "Retry",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    uiState.expenses.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CardBackground)
                                    .border(
                                        width = 1.dp,
                                        color = InputBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 24.dp, vertical = 28.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(
                                            color = PrimaryGreen.copy(alpha = 0.1f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "No expenses yet",
                                    color = TitleColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Shared household expenses will show up here newest first.",
                                    color = SubtitleGray,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = onAddExpenseClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrimaryGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Add expense",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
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
                                        color = PrimaryGreen.copy(alpha = 0.6f)
                                    ),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 8.dp,
                                    bottom = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    items = uiState.expenses,
                                    key = { it.id }
                                ) { expense ->
                                    ExpenseHistoryRow(
                                        item = expense,
                                        onClick = { onExpenseClick(expense.id) },
                                        onDeleteClick = { onDeleteClick(expense.id) }
                                    )
                                }

                                if (uiState.isLoadingMore) {
                                    item(key = "loading_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = PrimaryGreen,
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.5.dp
                                            )
                                        }
                                    }
                                } else if (uiState.loadMoreError != null) {
                                    item(key = "load_more_error") {
                                        LoadMoreErrorFooter(
                                            message = uiState.loadMoreError,
                                            onRetryClick = onRetryLoadMoreClick
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.expenses.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScreenBackground)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onAddExpenseClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Add expense",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 80.dp)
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

@Composable
private fun ExpenseHistoryRow(
    item: ExpenseHistoryRowUi,
    onClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .border(
                width = 1.dp,
                color = InputBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (item.canEdit) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = PrimaryGreen.copy(alpha = 0.1f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription = null,
                tint = PrimaryGreen,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = TitleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Paid by ${item.payerName}",
                color = SubtitleGray,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.formattedDateTime,
                color = SubtitleGray,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = item.formattedAmount,
                color = TitleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1
            )
            if (item.canEdit) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit expense",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete expense",
                        tint = ErrorRed,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onDeleteClick)
                    )
                }
            }
        }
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
            .background(CardBackground)
            .border(
                width = 1.dp,
                color = ErrorRed.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            color = ErrorRed,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        OutlinedButton(
            onClick = onRetryClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, PrimaryGreen),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Retry",
                color = PrimaryGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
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