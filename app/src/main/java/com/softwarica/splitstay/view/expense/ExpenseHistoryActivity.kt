package com.softwarica.splitstay.view.expense

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.softwarica.splitstay.navigation.AppNavigator
import com.softwarica.splitstay.ui.theme.SplitStayTheme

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

                val deleteExpenseLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        expenseUpdatedSignal++
                    }
                }

                ExpenseHistoryRoute(
                    householdId = householdId,
                    expenseAddedSignal = expenseAddedSignal,
                    expenseUpdatedSignal = expenseUpdatedSignal,
                    onBackClick = { finish() },
                    onAddExpenseClick = { id ->
                        addExpenseLauncher.launch(AppNavigator.addExpenseIntent(this, id))
                    },
                    onExpenseClick = { hId, eId ->
                        editExpenseLauncher.launch(AppNavigator.editExpenseIntent(this, hId, eId))
                    },
                    onDeleteExpenseClick = { hId, eId ->
                        deleteExpenseLauncher.launch(AppNavigator.deleteExpenseIntent(this, hId, eId))
                    }
                )
            }
        }
    }
}