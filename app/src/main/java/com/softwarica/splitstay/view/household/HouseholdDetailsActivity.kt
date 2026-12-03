package com.softwarica.splitstay.view.household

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

/**
 * Activity that hosts the Household Details screen.
 * Receives the household ID via Intent extra "HOUSEHOLD_ID".
 */
class HouseholdDetailsActivity : ComponentActivity() {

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

                HouseholdDetailsRoute(
                    householdId = householdId,
                    expenseAddedSignal = expenseAddedSignal,
                    onBackClick = { finish() },
                    onEditClick = { id ->
                        AppNavigator.toEditHousehold(this, id)
                    },
                    onAddExpenseClick = { id ->
                        addExpenseLauncher.launch(AppNavigator.addExpenseIntent(this, id))
                    },
                    onExpenseHistoryClick = { id ->
                        AppNavigator.toExpenseHistory(this, id)
                    },
                    onHouseholdDeleted = {
                        AppNavigator.toHome(this)
                    },
                    onHouseholdLeft = {
                        AppNavigator.toHome(this)
                    }
                )
            }
        }
    }
}
