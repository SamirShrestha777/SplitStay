package com.softwarica.splitstay.view.household

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.view.budget.BudgetsRoute
import com.softwarica.splitstay.view.components.MainNavTab
import com.softwarica.splitstay.view.components.SplitStayBottomBar
import com.softwarica.splitstay.view.expense.ExpenseDetailActivity
import com.softwarica.splitstay.view.expense.ExpenseHistoryRoute
import com.softwarica.splitstay.view.notification.NotificationPopupHost
import com.softwarica.splitstay.view.repayment.RepaymentHistoryRoute
import com.softwarica.splitstay.viewmodel.budget.BudgetViewModel
import com.softwarica.splitstay.viewmodel.expense.ExpenseHistoryViewModel
import com.softwarica.splitstay.viewmodel.household.HouseholdOverviewViewModel
import com.softwarica.splitstay.viewmodel.repayment.RepaymentHistoryViewModel
import androidx.compose.material3.Text

class HouseholdHostActivity : ComponentActivity() {

    private var householdIdState by mutableStateOf("")
    private var selectedTabState by mutableStateOf(MainNavTab.OVERVIEW)
    private var initialTabState by mutableStateOf(MainNavTab.OVERVIEW)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.light(
            Color.Transparent.toArgb(),
            Color.Transparent.toArgb()
        )
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        val incomingHouseholdId = intent.getStringExtra(EXTRA_HOUSEHOLD_ID).orEmpty()
        val incomingInitialTab = MainNavTab.fromExtra(
            intent.getStringExtra(EXTRA_INITIAL_TAB),
            default = MainNavTab.OVERVIEW
        )

        householdIdState = savedInstanceState?.getString(STATE_HOUSEHOLD_ID)
            ?: incomingHouseholdId
        selectedTabState = savedInstanceState?.getString(STATE_SELECTED_TAB)
            ?.let { MainNavTab.fromExtra(it, default = incomingInitialTab) }
            ?: incomingInitialTab
        initialTabState = savedInstanceState?.getString(STATE_INITIAL_TAB)
            ?.let { MainNavTab.fromExtra(it, default = incomingInitialTab) }
            ?: incomingInitialTab

        setContent {
            SplitStayTheme {
                HouseholdHostRoute(
                    householdId = householdIdState,
                    selectedTab = selectedTabState,
                    initialTab = initialTabState,
                    onTabSelected = { tab -> selectedTabState = tab }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        val incomingHouseholdId = intent.getStringExtra(EXTRA_HOUSEHOLD_ID)
        if (!incomingHouseholdId.isNullOrBlank()) {
            householdIdState = incomingHouseholdId
        }

        if (intent.hasExtra(EXTRA_INITIAL_TAB)) {
            val requestedTab = MainNavTab.fromExtra(
                intent.getStringExtra(EXTRA_INITIAL_TAB),
                default = selectedTabState
            )
            selectedTabState = requestedTab
            initialTabState = requestedTab
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_HOUSEHOLD_ID, householdIdState)
        outState.putString(STATE_SELECTED_TAB, selectedTabState.name)
        outState.putString(STATE_INITIAL_TAB, initialTabState.name)
    }

    companion object {
        const val EXTRA_HOUSEHOLD_ID = "HOUSEHOLD_ID"
        const val EXTRA_INITIAL_TAB = "INITIAL_TAB"
        private const val STATE_HOUSEHOLD_ID = "state_household_id"
        private const val STATE_SELECTED_TAB = "state_selected_tab"
        private const val STATE_INITIAL_TAB = "state_initial_tab"
    }
}

private const val HOST_TAB_REFRESH_DEBOUNCE_NANOS = 300_000_000L

@Composable
private fun HouseholdHostRoute(
    householdId: String,
    selectedTab: MainNavTab,
    initialTab: MainNavTab,
    onTabSelected: (MainNavTab) -> Unit
) {
    val context = LocalContext.current
    val saveableStateHolder = rememberSaveableStateHolder()

    val overviewViewModel: HouseholdOverviewViewModel = viewModel(
        key = "overview_$householdId",
        factory = HouseholdOverviewViewModel.Factory(householdId.takeIf { it.isNotBlank() })
    )
    val expenseHistoryViewModel: ExpenseHistoryViewModel = viewModel(
        key = "expenses_$householdId",
        factory = ExpenseHistoryViewModel.Factory(householdId)
    )
    val repaymentViewModel: RepaymentHistoryViewModel = viewModel(
        key = "repayments_$householdId",
        factory = RepaymentHistoryViewModel.Factory(householdId)
    )
    val budgetViewModel: BudgetViewModel = viewModel(
        key = "budgets_$householdId",
        factory = BudgetViewModel.Factory(householdId)
    )

    val overviewState by overviewViewModel.uiState.collectAsState()
    val repaymentState by repaymentViewModel.uiState.collectAsState()
    val hasUnreadNotifications =
        overviewState.hasUnreadNotifications || repaymentState.hasUnreadNotifications
    val headerHouseholdName = overviewState.householdName.ifBlank { repaymentState.householdName }
    val headerUserInitials = repaymentState.userInitials.ifBlank {
        overviewState.userName
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
    }

    val currentTab by rememberUpdatedState(selectedTab)
    val currentOverviewLoaded by rememberUpdatedState(overviewState.householdId != null)
    val currentHouseholdId by rememberUpdatedState(householdId)

    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var headerRefreshKey by remember { mutableIntStateOf(0) }
    var skipNextResumeRefresh by remember { mutableStateOf(false) }
    var previousHouseholdId by remember { mutableStateOf<String?>(null) }
    var previousTab by remember { mutableStateOf<MainNavTab?>(null) }
    var lastOverviewLoadNanos by remember { mutableLongStateOf(0L) }
    var lastRepaymentLoadNanos by remember { mutableLongStateOf(0L) }

    fun refreshOverviewIfNeeded(force: Boolean = true) {
        val now = System.nanoTime()
        if (!force && now - lastOverviewLoadNanos in 0L until HOST_TAB_REFRESH_DEBOUNCE_NANOS) return
        lastOverviewLoadNanos = now
        overviewViewModel.load()
    }

    fun refreshRepaymentsIfNeeded(force: Boolean = true) {
        val now = System.nanoTime()
        if (!force && now - lastRepaymentLoadNanos in 0L until HOST_TAB_REFRESH_DEBOUNCE_NANOS) return
        lastRepaymentLoadNanos = now
        repaymentViewModel.refresh()
    }

    fun syncAfterExpenseMutation(
        onExpenseTabAction: () -> Unit
    ) {
        skipNextResumeRefresh = true
        onExpenseTabAction()
        if (currentTab == MainNavTab.OVERVIEW || currentOverviewLoaded) {
            refreshOverviewIfNeeded(force = true)
        }
        budgetViewModel.refresh(force = true)
        refreshRepaymentsIfNeeded(force = true)
    }

    val addExpenseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            syncAfterExpenseMutation {
                if (currentTab == MainNavTab.EXPENSES) {
                    expenseHistoryViewModel.onExpenseAdded()
                } else {
                    expenseHistoryViewModel.reload(showFullScreenLoadingIfEmpty = false)
                }
            }
        }
    }

    val editExpenseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            syncAfterExpenseMutation {
                expenseHistoryViewModel.onExpenseUpdated()
            }
        }
    }

    val editRepaymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            refreshRepaymentsIfNeeded(force = true)
            if (currentTab == MainNavTab.OVERVIEW || currentOverviewLoaded) {
                refreshOverviewIfNeeded(force = true)
            }
        }
    }

    val deleteExpenseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            syncAfterExpenseMutation {
                expenseHistoryViewModel.onExpenseDeleted()
            }
        }
    }

    val detailExpenseLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            when (result.data?.getStringExtra(ExpenseDetailActivity.EXTRA_DETAIL_ACTION)) {
                ExpenseDetailActivity.ACTION_DELETED -> {
                    syncAfterExpenseMutation {
                        expenseHistoryViewModel.onExpenseDeleted()
                    }
                }
                ExpenseDetailActivity.ACTION_UPDATED -> {
                    syncAfterExpenseMutation {
                        expenseHistoryViewModel.reload(showFullScreenLoadingIfEmpty = false)
                    }
                }
            }
        }
    }

    LaunchedEffect(householdId, selectedTab) {
        val householdChanged = previousHouseholdId != null && previousHouseholdId != householdId
        val prevTab = if (householdChanged) null else previousTab
        previousHouseholdId = householdId
        previousTab = selectedTab

        when (selectedTab) {
            MainNavTab.OVERVIEW -> refreshOverviewIfNeeded(force = false)
            MainNavTab.EXPENSES -> {
                if (prevTab != null && prevTab != MainNavTab.EXPENSES) {
                    expenseHistoryViewModel.onResumeRefresh()
                    headerRefreshKey++
                }
            }
            MainNavTab.REPAYMENTS -> {
                if (prevTab != null && prevTab != MainNavTab.REPAYMENTS) {
                    refreshRepaymentsIfNeeded(force = false)
                }
            }
            MainNavTab.BUDGETS -> {
                if (prevTab != null && prevTab != MainNavTab.BUDGETS) {
                    budgetViewModel.refresh()
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasResumedOnce by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (!hasResumedOnce) {
                    hasResumedOnce = true
                    return@LifecycleEventObserver
                }
                if (skipNextResumeRefresh) {
                    skipNextResumeRefresh = false
                    return@LifecycleEventObserver
                }
                when (currentTab) {
                    MainNavTab.OVERVIEW -> refreshOverviewIfNeeded(force = false)
                    MainNavTab.EXPENSES -> {
                        expenseHistoryViewModel.onResumeRefresh()
                        headerRefreshKey++
                    }
                    MainNavTab.REPAYMENTS -> refreshRepaymentsIfNeeded(force = false)
                    MainNavTab.BUDGETS -> budgetViewModel.refresh()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = showNotifications) {
        showNotifications = false
    }

    BackHandler(enabled = !showNotifications && selectedTab != initialTab) {
        onTabSelected(initialTab)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                saveableStateHolder.SaveableStateProvider(key = "${householdId}_${selectedTab.name}") {
                    when (selectedTab) {
                        MainNavTab.OVERVIEW -> HouseholdOverviewRoute(
                            householdId = currentHouseholdId.takeIf { it.isNotBlank() },
                            viewModel = overviewViewModel,
                            onNotificationsClick = { showNotifications = !showNotifications },
                            onAddExpenseClick = {
                                val targetId = overviewState.householdId ?: currentHouseholdId
                                if (targetId.isNotBlank()) {
                                    addExpenseLauncher.launch(
                                        AppNavigator.addExpenseIntent(context, targetId)
                                    )
                                }
                            },
                            onSettleUpClick = { onTabSelected(MainNavTab.REPAYMENTS) },
                            onBudgetsClick = { onTabSelected(MainNavTab.BUDGETS) },
                            onReviewRepaymentsClick = { onTabSelected(MainNavTab.REPAYMENTS) },
                            onSeeAllClick = { onTabSelected(MainNavTab.EXPENSES) }
                        )

                        MainNavTab.EXPENSES -> ExpenseHistoryRoute(
                            householdId = currentHouseholdId,
                            viewModel = expenseHistoryViewModel,
                            headerRefreshKey = headerRefreshKey,
                            hasUnreadNotifications = hasUnreadNotifications,
                            onSettingsClick = {
                                AppNavigator.toHouseholdDetails(context, currentHouseholdId)
                            },
                            onNotificationsClick = { showNotifications = !showNotifications },
                            onAddExpenseClick = { hId ->
                                addExpenseLauncher.launch(
                                    AppNavigator.addExpenseIntent(context, hId)
                                )
                            },
                            onExpenseClick = { hId, eId ->
                                detailExpenseLauncher.launch(
                                    AppNavigator.expenseDetailIntent(context, hId, eId)
                                )
                            },
                            onEditExpenseClick = { hId, eId ->
                                editExpenseLauncher.launch(
                                    AppNavigator.editExpenseIntent(context, hId, eId)
                                )
                            },
                            onDeleteExpenseClick = { hId, eId ->
                                deleteExpenseLauncher.launch(
                                    AppNavigator.deleteExpenseIntent(context, hId, eId)
                                )
                            }
                        )

                        MainNavTab.BUDGETS -> BudgetsRoute(
                            householdId = currentHouseholdId,
                            viewModel = budgetViewModel,
                            householdName = headerHouseholdName,
                            userInitials = headerUserInitials,
                            hasUnreadNotifications = hasUnreadNotifications,
                            onNotificationsClick = { showNotifications = !showNotifications },
                            onSettingsClick = {
                                AppNavigator.toHouseholdDetails(context, currentHouseholdId)
                            },
                            onCreateBudget = { month ->
                                AppNavigator.toBudgetForm(context, currentHouseholdId, month)
                            },
                            onEditBudget = { month, amount ->
                                AppNavigator.toBudgetForm(context, currentHouseholdId, month, amount)
                            }
                        )

                        MainNavTab.REPAYMENTS -> RepaymentHistoryRoute(
                            householdId = currentHouseholdId,
                            viewModel = repaymentViewModel,
                            onNotificationsClick = { showNotifications = !showNotifications },
                            onHouseholdSettingsClick = {
                                AppNavigator.toHouseholdDetails(context, currentHouseholdId)
                            },
                            onEditRepaymentClick = { item ->
                                editRepaymentLauncher.launch(
                                    AppNavigator.editRepaymentIntent(
                                        context,
                                        currentHouseholdId,
                                        item.id
                                    )
                                )
                            }
                        )
                    }
                }
                if (selectedTab == MainNavTab.BUDGETS && currentHouseholdId.isNotBlank()) {
                    androidx.compose.material3.ExtendedFloatingActionButton(
                        onClick = {
                            AppNavigator.toBudgetForm(
                                context,
                                currentHouseholdId,
                                java.time.YearMonth.now()
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 20.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        text = {
                            Text(
                                text = "Add Budget",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null
                            )
                        }
                    )
                }
            }

            SplitStayBottomBar(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected
            )
        }

        if (showNotifications) {
            NotificationPopupHost(
                householdId = currentHouseholdId,
                onDismiss = { showNotifications = false }
            )
        }
    }
}