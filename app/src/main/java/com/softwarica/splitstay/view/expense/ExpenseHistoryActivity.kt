package com.softwarica.splitstay.view.expense

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.repository.HouseholdDetailsRepository
import com.softwarica.splitstay.repository.SupabaseClientProvider
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.notification.NotificationPopupHost
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryViewModel
import io.github.jan.supabase.auth.auth

class ExpenseHistoryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""

        setContent {
            SplitStayTheme {
                var expenseAddedSignal by remember { mutableIntStateOf(0) }
                val addExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        expenseAddedSignal++
                    }
                }

                var expenseUpdatedSignal by remember { mutableIntStateOf(0) }
                val editExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        expenseUpdatedSignal++
                    }
                }

                var expenseDeletedSignal by remember { mutableIntStateOf(0) }
                val deleteExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        expenseDeletedSignal++
                    }
                }

                var detailUpdatedSignal by remember { mutableIntStateOf(0) }
                val detailExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val action = result.data?.getStringExtra(ExpenseDetailActivity.EXTRA_DETAIL_ACTION)
                        when (action) {
                            ExpenseDetailActivity.ACTION_DELETED -> expenseDeletedSignal++
                            ExpenseDetailActivity.ACTION_UPDATED -> detailUpdatedSignal++
                        }
                    }
                }

                ExpenseHistoryActivityRoute(
                    householdId = householdId,
                    expenseAddedSignal = expenseAddedSignal,
                    expenseUpdatedSignal = expenseUpdatedSignal,
                    expenseDeletedSignal = expenseDeletedSignal,
                    detailUpdatedSignal = detailUpdatedSignal,

                    onSettingsClick = {
                        AppNavigator.toHouseholdDetails(this@ExpenseHistoryActivity, householdId)
                    },

                    onAddExpenseClick = { id: String ->
                        addExpenseLauncher.launch(
                            AppNavigator.addExpenseIntent(this@ExpenseHistoryActivity, id)
                        )
                    },
                    onExpenseClick = { hId: String, eId: String ->
                        detailExpenseLauncher.launch(
                            AppNavigator.expenseDetailIntent(this@ExpenseHistoryActivity, hId, eId)
                        )
                    },
                    onEditExpenseClick = { hId: String, eId: String ->
                        editExpenseLauncher.launch(
                            AppNavigator.editExpenseIntent(this@ExpenseHistoryActivity, hId, eId)
                        )
                    },
                    onDeleteExpenseClick = { hId: String, eId: String ->
                        deleteExpenseLauncher.launch(
                            AppNavigator.deleteExpenseIntent(this@ExpenseHistoryActivity, hId, eId)
                        )
                    },
                    onBottomNavClick = { tab ->
                        when (tab) {
                            ExpenseBottomTab.OVERVIEW ->
                                AppNavigator.toHouseholdOverview(
                                    this@ExpenseHistoryActivity,
                                    householdId
                                )
                            ExpenseBottomTab.REPAYMENTS ->
                                AppNavigator.toRepaymentHistory(
                                    this@ExpenseHistoryActivity,
                                    householdId
                                )
                            else -> Unit
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ExpenseHistoryActivityRoute(
    householdId: String,
    expenseAddedSignal: Int = 0,
    expenseUpdatedSignal: Int = 0,
    expenseDeletedSignal: Int = 0,
    detailUpdatedSignal: Int = 0,
    onSettingsClick: () -> Unit = {},
    onAddExpenseClick: (String) -> Unit = {},
    onExpenseClick: (String, String) -> Unit = { _, _ -> },
    onEditExpenseClick: (String, String) -> Unit = { _, _ -> },
    onDeleteExpenseClick: (String, String) -> Unit = { _, _ -> },
    onBottomNavClick: (ExpenseBottomTab) -> Unit = {}
) {
    val viewModel: ExpenseHistoryViewModel = viewModel(
        factory = ExpenseHistoryViewModel.Factory(householdId)
    )
    val uiState by viewModel.uiState.collectAsState()

    val detailsRepo = remember { HouseholdDetailsRepository() }
    var householdName by remember { mutableStateOf("") }
    var userInitials by remember { mutableStateOf("") }
    var headerRefreshKey by remember { mutableIntStateOf(0) }

    var showNotifications by remember { mutableStateOf(false) }

    BackHandler(enabled = showNotifications) {
        showNotifications = false
    }

    LaunchedEffect(householdId, headerRefreshKey) {
        detailsRepo.getHouseholdDetails(householdId).onSuccess { details ->
            householdName = details.name
            val myId = detailsRepo.currentUserId()
            val myName = details.members.firstOrNull { it.userId == myId }?.name
            userInitials = initialsFor(myName).ifBlank { emailInitial() }
        }
    }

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

    LaunchedEffect(expenseDeletedSignal) {
        if (expenseDeletedSignal > 0) {
            viewModel.onExpenseDeleted()
        }
    }

    LaunchedEffect(detailUpdatedSignal) {
        if (detailUpdatedSignal > 0) {
            viewModel.reload(showFullScreenLoadingIfEmpty = false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasResumedOnce by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasResumedOnce) {
                    viewModel.onResumeRefresh()
                    headerRefreshKey++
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

    Box(modifier = Modifier.fillMaxSize()) {
        ExpenseHistoryScreen(
            uiState = uiState,
            householdName = householdName,
            userInitials = userInitials,
            onSettingsClick = onSettingsClick,
            onReloadClick = { viewModel.reload() },
            onNotificationsClick = { showNotifications = !showNotifications },
            onRetryClick = { viewModel.reload() },
            onLoadMore = viewModel::loadMore,
            onRetryLoadMoreClick = viewModel::retryLoadMore,
            onAddExpenseClick = { onAddExpenseClick(householdId) },
            onExpenseClick = { expenseId -> onExpenseClick(householdId, expenseId) },
            onEditClick = { expenseId -> onEditExpenseClick(householdId, expenseId) },
            onDeleteClick = { expenseId -> onDeleteExpenseClick(householdId, expenseId) },
            onBottomNavClick = onBottomNavClick,
            onSnackbarShown = viewModel::onSnackbarMessageShown
        )

        if (showNotifications) {
            NotificationPopupHost(
                householdId = householdId,
                onDismiss = { showNotifications = false }
            )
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