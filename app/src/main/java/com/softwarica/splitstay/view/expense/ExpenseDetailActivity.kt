package com.softwarica.splitstay.view.expense

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.ui.theme.SplitStayTheme
import com.softwarica.splitstay.viewmodel.expense.ExpenseDetailViewModel

class ExpenseDetailActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val householdId = intent.getStringExtra("HOUSEHOLD_ID") ?: ""
        val expenseId = intent.getStringExtra("EXPENSE_ID") ?: ""

        setContent {
            SplitStayTheme {
                var didUpdateExpense by rememberSaveable { mutableStateOf(false) }
                var editedSignal by remember { mutableIntStateOf(0) }
                var isNavigatingToAction by remember { mutableStateOf(false) }

                LaunchedEffect(didUpdateExpense) {
                    if (didUpdateExpense) {
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_DETAIL_ACTION, ACTION_UPDATED)
                        )
                    }
                }

                val editExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    isNavigatingToAction = false
                    if (result.resultCode == RESULT_OK) {
                        didUpdateExpense = true
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_DETAIL_ACTION, ACTION_UPDATED)
                        )
                        editedSignal++
                    }
                }

                val deleteExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    isNavigatingToAction = false
                    if (result.resultCode == RESULT_OK) {
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_DETAIL_ACTION, ACTION_DELETED)
                        )
                        finish()
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            isNavigatingToAction = false
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                ExpenseDetailRoute(
                    householdId = householdId,
                    expenseId = expenseId,
                    editedSignal = editedSignal,
                    isActionInFlight = isNavigatingToAction,
                    onEditClick = {
                        if (!isNavigatingToAction) {
                            isNavigatingToAction = true
                            editExpenseLauncher.launch(
                                AppNavigator.editExpenseIntent(
                                    this@ExpenseDetailActivity,
                                    householdId,
                                    expenseId
                                )
                            )
                        }
                    },
                    onDeleteClick = {
                        if (!isNavigatingToAction) {
                            isNavigatingToAction = true
                            deleteExpenseLauncher.launch(
                                AppNavigator.deleteExpenseIntent(
                                    this@ExpenseDetailActivity,
                                    householdId,
                                    expenseId
                                )
                            )
                        }
                    },
                    onBackToHistoryClick = {
                        if (!isNavigatingToAction) {
                            isNavigatingToAction = true
                            setResult(RESULT_CANCELED)
                            finish()
                        }
                    },
                    onBackClick = {
                        if (!isNavigatingToAction) {
                            isNavigatingToAction = true
                            if (didUpdateExpense) {
                                setResult(
                                    RESULT_OK,
                                    Intent().putExtra(EXTRA_DETAIL_ACTION, ACTION_UPDATED)
                                )
                            } else {
                                setResult(RESULT_CANCELED)
                            }
                            finish()
                        }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_DETAIL_ACTION = "DETAIL_ACTION"
        const val ACTION_UPDATED = "UPDATED"
        const val ACTION_DELETED = "DELETED"
    }
}

@Composable
fun ExpenseDetailRoute(
    householdId: String,
    expenseId: String,
    editedSignal: Int = 0,
    isActionInFlight: Boolean = false,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onBackToHistoryClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val viewModel: ExpenseDetailViewModel = viewModel(
        factory = ExpenseDetailViewModel.Factory(
            householdId = householdId,
            expenseId = expenseId
        )
    )
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(editedSignal) {
        if (editedSignal > 0) {
            viewModel.reload(showUpdatedSnackbar = true)
        }
    }

    ExpenseDetailScreen(
        uiState = uiState,
        isActionInFlight = isActionInFlight,
        onRetryClick = viewModel::retryLoad,
        onReloadClick = { viewModel.reload(showUpdatedSnackbar = false) },
        onEditClick = onEditClick,
        onDeleteClick = onDeleteClick,
        onBackToHistoryClick = onBackToHistoryClick,
        onSnackbarShown = viewModel::onSnackbarMessageShown,
        onBackClick = onBackClick
    )
}
